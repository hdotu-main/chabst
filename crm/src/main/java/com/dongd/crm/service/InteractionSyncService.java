package com.dongd.crm.service;

import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.crm.feign.PmsFeignService;
import com.dongd.crm.mapper.FavoriteProductMapper;
import com.dongd.crm.mapper.FavoriteStrategyMapper;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.entity.StrategyComment;
import com.dongd.crm.pojo.entity.StrategyReply;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 点赞/收藏数据定时落库服务
 * <p>
 * 将 Redis 中累计的点赞计数增量、收藏操作队列批量同步到数据库，
 * 请求链路不再直接写库，从而显著降低点赞/收藏接口耗时。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InteractionSyncService {

    private final StringRedisTemplate template;
    private final PmsFeignService pmsFeignService;
    private final CacheVersionUtil cacheVersionUtil;
    private final FavoriteStrategyMapper favoriteStrategyMapper;
    private final FavoriteProductMapper favoriteProductMapper;

    private static final String POP_HASH_LUA = """
            local data = redis.call('HGETALL', KEYS[1])
            if #data > 0 then
                redis.call('DEL', KEYS[1])
            end
            return data
            """;

    private static final DefaultRedisScript<List> POP_HASH_SCRIPT =
            new DefaultRedisScript<>(POP_HASH_LUA, List.class);

    private static final String POP_LIST_LUA = """
            local items = redis.call('LRANGE', KEYS[1], 0, -1)
            if #items > 0 then
                redis.call('DEL', KEYS[1])
            end
            return items
            """;

    private static final DefaultRedisScript<List> POP_LIST_SCRIPT =
            new DefaultRedisScript<>(POP_LIST_LUA, List.class);

    private static final String UNLOCK_LUA = """
            if redis.call('GET', KEYS[1]) == ARGV[1] then
                return redis.call('DEL', KEYS[1])
            end
            return 0
            """;

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT =
            new DefaultRedisScript<>(UNLOCK_LUA, Long.class);

    public void flush() {
        String token = UUID.randomUUID().toString();
        Boolean locked = template.opsForValue().setIfAbsent(
                RedisConstant.INTERACTION_SYNC_LOCK, token,
                RedisConstant.INTERACTION_SYNC_LOCK_TTL, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            return;
        }
        try {
            flushCounts();
            flushFavoriteOps();
        } catch (Exception e) {
            log.error("互动数据落库失败", e);
        } finally {
            try {
                template.execute(UNLOCK_SCRIPT, Collections.singletonList(RedisConstant.INTERACTION_SYNC_LOCK), token);
            } catch (Exception e) {
                log.warn("释放互动同步锁失败: {}", e.getMessage());
            }
        }
    }

    private void flushCounts() {
        List<String> entries = popStrings(RedisConstant.INTERACTION_PENDING_COUNTS, POP_HASH_SCRIPT);
        if (entries == null || entries.isEmpty()) {
            return;
        }
        for (int i = 0; i + 1 < entries.size(); i += 2) {
            String field = entries.get(i);
            long delta;
            try {
                delta = Long.parseLong(entries.get(i + 1));
            } catch (NumberFormatException e) {
                continue;
            }
            if (delta == 0) {
                continue;
            }
            try {
                applyCountDelta(field, delta);
            } catch (Exception e) {
                log.error("同步点赞计数失败, field={}, delta={}", field, delta, e);
                restoreCountDelta(field, delta);
            }
        }
    }

    private void applyCountDelta(String field, long delta) {
        String[] parts = field.split(":");
        if (parts.length < 3) {
            return;
        }
        String type = parts[0];
        String idStr = parts[2];
        Long id;
        try {
            id = Long.parseLong(idStr);
        } catch (NumberFormatException e) {
            return;
        }
        switch (type) {
            case "s" -> Db.lambdaUpdate(Strategy.class)
                    .eq(Strategy::getId, id)
                    .setSql("like_count = GREATEST(COALESCE(like_count, 0) + " + delta + ", 0)")
                    .update();
            case "c" -> Db.lambdaUpdate(StrategyComment.class)
                    .eq(StrategyComment::getId, id)
                    .setSql("like_count = GREATEST(COALESCE(like_count, 0) + " + delta + ", 0)")
                    .update();
            case "r" -> Db.lambdaUpdate(StrategyReply.class)
                    .eq(StrategyReply::getId, id)
                    .setSql("like_count = GREATEST(COALESCE(like_count, 0) + " + delta + ", 0)")
                    .update();
            case "pms4", "pms5" -> {
                var result = pmsFeignService.updateLikeCount(id, (int) delta);
                if (result == null || !"200".equals(result.getCode())) {
                    throw new IllegalStateException("更新讨论点赞数失败");
                }
            }
            case "member" -> {
                Db.lambdaUpdate(Member.class)
                        .eq(Member::getId, id)
                        .setSql("like_count = GREATEST(COALESCE(like_count, 0) + " + delta + ", 0)")
                        .update();
                cacheVersionUtil.bump(RedisConstant.MEMBER_BASIC_VERSION + id);
            }
            default -> {
            }
        }
    }

    private void restoreCountDelta(String field, long delta) {
        try {
            template.opsForHash().increment(RedisConstant.INTERACTION_PENDING_COUNTS, field, delta);
        } catch (Exception e) {
            log.error("恢复点赞计数增量失败, field={}, delta={}: {}", field, delta, e.getMessage());
        }
    }

    private void flushFavoriteOps() {
        List<String> ops = popStrings(RedisConstant.FAVORITE_PENDING_OPS, POP_LIST_SCRIPT);
        if (ops == null || ops.isEmpty()) {
            return;
        }
        List<String> failed = new ArrayList<>();
        for (String op : ops) {
            try {
                applyFavoriteOp(op);
            } catch (Exception e) {
                log.error("同步收藏操作失败, op={}", op, e);
                failed.add(op);
            }
        }
        // 保持原顺序放回队头，下一轮重试
        for (int i = failed.size() - 1; i >= 0; i--) {
            try {
                template.opsForList().leftPush(RedisConstant.FAVORITE_PENDING_OPS, failed.get(i));
            } catch (Exception e) {
                log.error("收藏操作重新入队失败: {}", failed.get(i), e);
            }
        }
    }

    /**
     * 操作格式：S/P | A/R | memberId | targetId | millis
     */
    private void applyFavoriteOp(String op) {
        if (op == null) {
            return;
        }
        String[] parts = op.split("\\|");
        if (parts.length < 5) {
            return;
        }
        String targetType = parts[0];
        boolean add = "A".equals(parts[1]);
        Long memberId;
        Long targetId;
        long millis;
        try {
            memberId = Long.parseLong(parts[2]);
            targetId = Long.parseLong(parts[3]);
            millis = Long.parseLong(parts[4]);
        } catch (NumberFormatException e) {
            return;
        }
        LocalDateTime createTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC);
        if ("S".equals(targetType)) {
            if (add) {
                int inserted = favoriteStrategyMapper.insertIgnore(memberId, targetId, createTime);
                if (inserted > 0) {
                    Db.lambdaUpdate(Strategy.class)
                            .eq(Strategy::getId, targetId)
                            .setSql("favorite_count = COALESCE(favorite_count, 0) + 1")
                            .update();
                }
            } else {
                int deleted = favoriteStrategyMapper.deleteByMemberAndStrategy(memberId, targetId);
                if (deleted > 0) {
                    Db.lambdaUpdate(Strategy.class)
                            .eq(Strategy::getId, targetId)
                            .setSql("favorite_count = GREATEST(COALESCE(favorite_count, 0) - 1, 0)")
                            .update();
                }
            }
        } else if ("P".equals(targetType)) {
            if (add) {
                favoriteProductMapper.insertIgnore(memberId, targetId, createTime);
            } else {
                favoriteProductMapper.deleteByMemberAndProduct(memberId, targetId);
            }
        }
    }

    private List<String> popStrings(String key, DefaultRedisScript<List> script) {
        try {
            Object raw = template.execute(script, Collections.singletonList(key));
            if (!(raw instanceof List<?> list) || list.isEmpty()) {
                return Collections.emptyList();
            }
            List<String> result = new ArrayList<>(list.size());
            for (Object item : list) {
                result.add(item == null ? null : item.toString());
            }
            return result;
        } catch (Exception e) {
            log.error("读取待同步数据失败, key={}: {}", key, e.getMessage());
            return Collections.emptyList();
        }
    }
}
