package com.dongd.crm.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.constant.RedisConstant;
import com.dongd.crm.mapper.FavoriteProductMapper;
import com.dongd.crm.mapper.FavoriteStrategyMapper;
import com.dongd.crm.pojo.entity.FavoriteProduct;
import com.dongd.crm.pojo.entity.FavoriteStrategy;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.entity.StrategyComment;
import com.dongd.crm.pojo.entity.StrategyReply;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 点赞/收藏互动 Redis 缓存服务
 * <p>
 * 点赞、收藏的写操作全部在 Redis 中完成（通过 Lua 脚本保证原子性并合并多次网络往返），
 * 数据库计数与收藏关系由 {@code InteractionSyncService} 定时批量落库。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InteractionCacheService {

    private final StringRedisTemplate template;
    private final FavoriteStrategyMapper favoriteStrategyMapper;
    private final FavoriteProductMapper favoriteProductMapper;

    /** 点赞目标元数据 */
    public record LikeTarget(Long memberId, Long categoryId) {
    }

    private static final String LIKE_TOGGLE_LUA = """
            local exists = redis.call('ZSCORE', KEYS[1], ARGV[1])
            local liked
            if exists then
                redis.call('ZREM', KEYS[1], ARGV[1])
                redis.call('ZREM', KEYS[2], ARGV[3])
                local d1 = redis.call('HINCRBY', KEYS[5], ARGV[4], -1)
                if d1 == 0 then redis.call('HDEL', KEYS[5], ARGV[4]) end
                local d2 = redis.call('HINCRBY', KEYS[5], ARGV[5], -1)
                if d2 == 0 then redis.call('HDEL', KEYS[5], ARGV[5]) end
                liked = 0
            else
                redis.call('ZADD', KEYS[1], ARGV[2], ARGV[1])
                redis.call('ZADD', KEYS[2], ARGV[2], ARGV[3])
                redis.call('INCR', KEYS[3])
                redis.call('INCR', KEYS[4])
                redis.call('HINCRBY', KEYS[5], ARGV[4], 1)
                redis.call('HINCRBY', KEYS[5], ARGV[5], 1)
                if ARGV[6] ~= '' then
                    local v = redis.call('HINCRBYFLOAT', KEYS[6], ARGV[6], ARGV[7])
                    if tonumber(v) > 0.02 then
                        local all = redis.call('HGETALL', KEYS[6])
                        for i = 1, #all, 2 do
                            redis.call('HSET', KEYS[6], all[i], tostring(tonumber(all[i + 1]) / 10))
                        end
                    end
                end
                liked = 1
            end
            return liked
            """;

    private static final DefaultRedisScript<Long> LIKE_TOGGLE_SCRIPT =
            new DefaultRedisScript<>(LIKE_TOGGLE_LUA, Long.class);

    /**
     * 收藏切换脚本
     * KEYS: 1 收藏 ZSet 2 已加载标记 3 待落库操作队列 4 兴趣权重 Hash
     * ARGV: 1 目标id 2 当前时间(毫秒) 3 操作类型(S/P) 4 用户id 5 分类id(可空) 6 兴趣增量
     */
    private static final String FAVORITE_TOGGLE_LUA = """
            if redis.call('EXISTS', KEYS[2]) == 0 then
                return -1
            end
            local exists = redis.call('ZSCORE', KEYS[1], ARGV[1])
            local added
            if exists then
                redis.call('ZREM', KEYS[1], ARGV[1])
                redis.call('RPUSH', KEYS[3], ARGV[3] .. '|R|' .. ARGV[4] .. '|' .. ARGV[1] .. '|' .. ARGV[2])
                added = 0
            else
                redis.call('ZADD', KEYS[1], ARGV[2], ARGV[1])
                redis.call('RPUSH', KEYS[3], ARGV[3] .. '|A|' .. ARGV[4] .. '|' .. ARGV[1] .. '|' .. ARGV[2])
                if ARGV[5] ~= '' then
                    local v = redis.call('HINCRBYFLOAT', KEYS[4], ARGV[5], ARGV[6])
                    if tonumber(v) > 0.02 then
                        local all = redis.call('HGETALL', KEYS[4])
                        for i = 1, #all, 2 do
                            redis.call('HSET', KEYS[4], all[i], tostring(tonumber(all[i + 1]) / 10))
                        end
                    end
                end
                added = 1
            end
            return added
            """;

    private static final DefaultRedisScript<Long> FAVORITE_TOGGLE_SCRIPT =
            new DefaultRedisScript<>(FAVORITE_TOGGLE_LUA, Long.class);

    private static final String FAVORITE_CHECK_LUA = """
            if redis.call('EXISTS', KEYS[2]) == 0 then
                return -1
            end
            if redis.call('ZSCORE', KEYS[1], ARGV[1]) then
                return 1
            end
            return 0
            """;

    private static final DefaultRedisScript<Long> FAVORITE_CHECK_SCRIPT =
            new DefaultRedisScript<>(FAVORITE_CHECK_LUA, Long.class);

    private static final String FAVORITE_IDS_LUA = """
            if redis.call('EXISTS', KEYS[1]) == 0 then
                return {'__NOT_LOADED__'}
            end
            return redis.call('ZREVRANGE', KEYS[2], 0, -1)
            """;

    private static final DefaultRedisScript<List> FAVORITE_IDS_SCRIPT =
            new DefaultRedisScript<>(FAVORITE_IDS_LUA, List.class);

    private static final String NOT_LOADED = "__NOT_LOADED__";

    /** 与历史 Redis 时间戳保持一致：本地时间按 UTC 转毫秒 */
    public static long nowScore() {
        return LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
    }

    public static LocalDateTime toLocalDateTime(long score) {
        return LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(score), ZoneOffset.UTC);
    }

    // ==================== 点赞 ====================

    /**
     * 解析点赞目标的真实作者与分类（优先读 Redis 元数据缓存）
     */
    public LikeTarget resolveLikeTarget(int code, Long id, Long fallbackTargetId, Long fallbackCategoryId) {
        if (code == 4 || code == 5) {
            return new LikeTarget(fallbackTargetId, fallbackCategoryId);
        }
        String key = RedisConstant.LIKE_TARGET_META + code + ":" + id;
        try {
            String cached = template.opsForValue().get(key);
            if (cached != null) {
                if ("NONE".equals(cached)) {
                    return null;
                }
                String[] parts = cached.split("\\|", -1);
                Long memberId = parseLong(parts[0]);
                Long categoryId = parts.length > 1 ? parseLong(parts[1]) : null;
                return new LikeTarget(memberId, categoryId);
            }
        } catch (Exception e) {
            log.warn("读取点赞目标缓存失败, key={}: {}", key, e.getMessage());
        }

        LikeTarget target = loadLikeTarget(code, id);
        try {
            if (target == null) {
                template.opsForValue().set(key, "NONE", 5, TimeUnit.MINUTES);
            } else {
                String value = (target.memberId() == null ? "NONE" : target.memberId().toString())
                        + "|" + (target.categoryId() == null ? "" : target.categoryId().toString());
                template.opsForValue().set(key, value, RedisConstant.LIKE_TARGET_META_TTL, TimeUnit.MINUTES);
            }
        } catch (Exception e) {
            log.warn("写入点赞目标缓存失败, key={}: {}", key, e.getMessage());
        }
        return target;
    }

    private LikeTarget loadLikeTarget(int code, Long id) {
        switch (code) {
            case 1 -> {
                Strategy strategy = Db.getById(id, Strategy.class);
                if (strategy == null) {
                    return null;
                }
                return new LikeTarget(strategy.getMemberId(), strategy.getCategoryId());
            }
            case 2 -> {
                StrategyComment comment = Db.getById(id, StrategyComment.class);
                if (comment == null) {
                    return null;
                }
                Long categoryId = null;
                if (comment.getStrategyId() != null) {
                    Strategy strategy = Db.getById(comment.getStrategyId(), Strategy.class);
                    if (strategy != null) {
                        categoryId = strategy.getCategoryId();
                    }
                }
                return new LikeTarget(comment.getMemberId(), categoryId);
            }
            case 3 -> {
                StrategyReply reply = Db.getById(id, StrategyReply.class);
                if (reply == null) {
                    return null;
                }
                return new LikeTarget(reply.getMemberId(), null);
            }
            default -> {
                return null;
            }
        }
    }

    /**
     * 在 Redis 中原子完成点赞切换、计数增量记录、通知与兴趣权重更新
     *
     * @return true=本次为点赞，false=本次为取消点赞
     */
    public boolean toggleLike(Long memberId, int code, Long id, Long targetMemberId, Long categoryId) {
        String likeKeyPrefix = switch (code) {
            case 1 -> RedisConstant.LIKE_STRATEGY;
            case 2 -> RedisConstant.LIKE_COMMENT;
            case 3, 5 -> RedisConstant.LIKE_REPLY;
            case 4 -> RedisConstant.LIKE_DISCUSSION;
            default -> null;
        };
        if (likeKeyPrefix == null) {
            return false;
        }
        long now = nowScore();
        String noticeMember = code + "/" + id + "/" + memberId;
        String targetCountField = switch (code) {
            case 1 -> "s:like:" + id;
            case 2 -> "c:like:" + id;
            case 3 -> "r:like:" + id;
            case 4 -> "pms4:like:" + id;
            default -> "pms5:like:" + id;
        };
        String memberCountField = "member:like:" + targetMemberId;
        List<String> keys = Arrays.asList(
                likeKeyPrefix + memberId,
                RedisConstant.LIKE + targetMemberId,
                RedisConstant.UNREAD_NOTICE + targetMemberId,
                RedisConstant.MEMBER_UNREAD_VERSION + targetMemberId,
                RedisConstant.INTERACTION_PENDING_COUNTS,
                RedisConstant.INTEREST + memberId
        );
        String categoryField = categoryId == null ? "" : categoryId.toString();
        Long result = template.execute(
                LIKE_TOGGLE_SCRIPT,
                keys,
                id.toString(),
                String.valueOf(now),
                noticeMember,
                targetCountField,
                memberCountField,
                categoryField,
                "0.02"
        );
        return result != null && result == 1L;
    }

    // ==================== 收藏 ====================

    public boolean toggleFavoriteStrategy(Long userId, Long strategyId, Long categoryId) {
        return toggleFavorite(true, userId, strategyId, categoryId, "S");
    }

    public boolean toggleFavoriteProduct(Long userId, Long productId) {
        return toggleFavorite(false, userId, productId, null, "P");
    }

    private boolean toggleFavorite(boolean strategy, Long userId, Long targetId, Long categoryId, String opType) {
        String favKey = getFavoriteKey(strategy, userId);
        String loadedKey = getFavoriteLoadedKey(strategy, userId);
        long now = nowScore();
        String categoryField = categoryId == null ? "" : categoryId.toString();
        List<String> keys = Arrays.asList(
                favKey,
                loadedKey,
                RedisConstant.FAVORITE_PENDING_OPS,
                RedisConstant.INTEREST + userId
        );
        Long result = template.execute(
                FAVORITE_TOGGLE_SCRIPT,
                keys,
                targetId.toString(),
                String.valueOf(now),
                opType,
                userId.toString(),
                categoryField,
                strategy ? "0.01" : "0"
        );
        if (result != null && result == -1L) {
            // 缓存未初始化，先从数据库加载该用户的收藏
            ensureFavoriteLoaded(strategy, userId);
            result = template.execute(
                    FAVORITE_TOGGLE_SCRIPT,
                    keys,
                    targetId.toString(),
                    String.valueOf(now),
                    opType,
                    userId.toString(),
                    categoryField,
                    strategy ? "0.01" : "0"
            );
        }
        return result != null && result == 1L;
    }

    /**
     * 查询用户是否已收藏某攻略
     */
    public boolean isFavoriteStrategy(Long userId, Long strategyId) {
        if (userId == null) {
            return false;
        }
        String favKey = RedisConstant.FAVORITE_STRATEGY + userId;
        String loadedKey = RedisConstant.FAVORITE_STRATEGY_LOADED + userId;
        List<String> keys = Arrays.asList(favKey, loadedKey);
        Long result = template.execute(FAVORITE_CHECK_SCRIPT, keys, strategyId.toString());
        if (result != null && result == -1L) {
            ensureFavoriteLoaded(true, userId);
            result = template.execute(FAVORITE_CHECK_SCRIPT, keys, strategyId.toString());
        }
        return result != null && result == 1L;
    }

    /**
     * 获取用户收藏的商品 id 列表（按收藏时间倒序）
     */
    public List<Long> listFavoriteProductIds(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        List<String> ids = readFavoriteIds(false, userId);
        if (ids.size() == 1 && NOT_LOADED.equals(ids.get(0))) {
            ensureFavoriteLoaded(false, userId);
            ids = readFavoriteIds(false, userId);
        }
        List<Long> result = new ArrayList<>();
        for (String id : ids) {
            if (NOT_LOADED.equals(id)) {
                continue;
            }
            Long parsed = parseLong(id);
            if (parsed != null) {
                result.add(parsed);
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<String> readFavoriteIds(boolean strategy, Long userId) {
        String favKey = getFavoriteKey(strategy, userId);
        String loadedKey = getFavoriteLoadedKey(strategy, userId);
        Object raw = template.execute(FAVORITE_IDS_SCRIPT, Arrays.asList(loadedKey, favKey));
        if (!(raw instanceof List<?> list)) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>(list.size());
        for (Object item : list) {
            result.add(item == null ? "" : item.toString());
        }
        return result;
    }

    /**
     * 确保用户的攻略收藏缓存已从数据库加载
     */
    public void ensureFavoriteStrategyLoaded(Long userId) {
        ensureFavoriteLoaded(true, userId);
    }

    /**
     * 按收藏时间倒序分页读取攻略收藏（需先确保缓存已加载）
     */
    public Set<ZSetOperations.TypedTuple<String>> rangeFavoriteStrategyWithScores(Long userId, long maxScore, int count) {
        return template.opsForZSet().reverseRangeByScoreWithScores(
                RedisConstant.FAVORITE_STRATEGY + userId, 0, maxScore, 0, count);
    }

    private void ensureFavoriteLoaded(boolean strategy, Long userId) {
        String loadedKey = getFavoriteLoadedKey(strategy, userId);
        if (Boolean.TRUE.equals(template.hasKey(loadedKey))) {
            return;
        }
        String lockKey = (strategy ? RedisConstant.FAVORITE_STRATEGY_LOAD_LOCK : RedisConstant.FAVORITE_PRODUCT_LOAD_LOCK) + userId;
        for (int i = 0; i < 10; i++) {
            Boolean locked = template.opsForValue().setIfAbsent(lockKey, "1", 5, TimeUnit.SECONDS);
            if (Boolean.TRUE.equals(locked)) {
                try {
                    if (Boolean.TRUE.equals(template.hasKey(loadedKey))) {
                        return;
                    }
                    loadFavoriteFromDb(strategy, userId);
                } finally {
                    template.delete(lockKey);
                }
                return;
            }
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            if (Boolean.TRUE.equals(template.hasKey(loadedKey))) {
                return;
            }
        }
        // 获取锁超时兜底：直接加载（ZADD 幂等）
        if (!Boolean.TRUE.equals(template.hasKey(loadedKey))) {
            loadFavoriteFromDb(strategy, userId);
        }
    }

    private void loadFavoriteFromDb(boolean strategy, Long userId) {
        String favKey = getFavoriteKey(strategy, userId);
        String loadedKey = getFavoriteLoadedKey(strategy, userId);
        long now = nowScore();
        Set<ZSetOperations.TypedTuple<String>> tuples = new HashSet<>();
        long maxTime = 0L;
        if (strategy) {
            List<FavoriteStrategy> rows = favoriteStrategyMapper.selectList(
                    Wrappers.<FavoriteStrategy>lambdaQuery().eq(FavoriteStrategy::getMemberId, userId));
            for (FavoriteStrategy row : rows) {
                if (row.getStrategyId() == null) {
                    continue;
                }
                long score = row.getCreateTime() == null ? now : row.getCreateTime().toInstant(ZoneOffset.UTC).toEpochMilli();
                maxTime = Math.max(maxTime, score);
                tuples.add(ZSetOperations.TypedTuple.of(row.getStrategyId().toString(), (double) score));
            }
        } else {
            List<FavoriteProduct> rows = favoriteProductMapper.selectList(
                    Wrappers.<FavoriteProduct>lambdaQuery().eq(FavoriteProduct::getMemberId, userId));
            for (FavoriteProduct row : rows) {
                if (row.getProductId() == null) {
                    continue;
                }
                long score = row.getCreateTime() == null ? now : row.getCreateTime().toInstant(ZoneOffset.UTC).toEpochMilli();
                maxTime = Math.max(maxTime, score);
                tuples.add(ZSetOperations.TypedTuple.of(row.getProductId().toString(), (double) score));
            }
        }
        if (!tuples.isEmpty()) {
            template.opsForZSet().add(favKey, tuples);
        }
        // 避免历史数据时间戳恰好等于当前毫秒时被分页最大值截断
        template.opsForValue().set(loadedKey, String.valueOf(maxTime), RedisConstant.FAVORITE_CACHE_TTL, TimeUnit.HOURS);
    }

    private String getFavoriteKey(boolean strategy, Long userId) {
        return (strategy ? RedisConstant.FAVORITE_STRATEGY : RedisConstant.FAVORITE_PRODUCT) + userId;
    }

    private String getFavoriteLoadedKey(boolean strategy, Long userId) {
        return (strategy ? RedisConstant.FAVORITE_STRATEGY_LOADED : RedisConstant.FAVORITE_PRODUCT_LOADED) + userId;
    }

    /**
     * 查询攻略收藏对应的分类 id（优先读 Redis 元数据缓存，返回 null 表示攻略不存在）
     */
    public StrategyMeta resolveFavoriteStrategy(Long strategyId) {
        String key = RedisConstant.FAVORITE_STRATEGY_META + strategyId;
        try {
            String cached = template.opsForValue().get(key);
            if (cached != null) {
                if ("NONE".equals(cached)) {
                    return null;
                }
                return new StrategyMeta(true, parseLong(cached));
            }
        } catch (Exception e) {
            log.warn("读取收藏攻略元数据缓存失败, key={}: {}", key, e.getMessage());
        }
        Strategy strategy = Db.getById(strategyId, Strategy.class);
        if (strategy == null) {
            try {
                template.opsForValue().set(key, "NONE", 5, TimeUnit.MINUTES);
            } catch (Exception ignored) {
            }
            return null;
        }
        String value = strategy.getCategoryId() == null ? "" : strategy.getCategoryId().toString();
        try {
            template.opsForValue().set(key, value, RedisConstant.FAVORITE_STRATEGY_META_TTL, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入收藏攻略元数据缓存失败, key={}: {}", key, e.getMessage());
        }
        return new StrategyMeta(true, strategy.getCategoryId());
    }

    public record StrategyMeta(boolean exists, Long categoryId) {
    }

    /**
     * 清理缓存（收藏缓存加载标记等）
     */
    public void invalidateFavoriteStrategyCache(Long memberId, Long strategyId) {
        try {
            template.opsForZSet().remove(RedisConstant.FAVORITE_STRATEGY + memberId, strategyId.toString());
        } catch (Exception e) {
            log.warn("清理收藏缓存失败: {}", e.getMessage());
        }
    }

    public void invalidateStrategyMeta(Long strategyId) {
        try {
            template.delete(RedisConstant.FAVORITE_STRATEGY_META + strategyId);
            template.delete(RedisConstant.LIKE_TARGET_META + "1:" + strategyId);
        } catch (Exception e) {
            log.warn("清理攻略元数据缓存失败: strategyId={}, {}", strategyId, e.getMessage());
        }
    }

    private static Long parseLong(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
