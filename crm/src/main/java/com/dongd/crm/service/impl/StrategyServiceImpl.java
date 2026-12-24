package com.dongd.crm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.constant.SystemConstant;
import com.dongd.common.pojo.dto.crm.StrategyDto;
import com.dongd.common.pojo.dto.crm.StrategySearchDto;
import com.dongd.common.pojo.dto.pms.CategoryDto;
import com.dongd.common.pojo.dto.pms.ProductDto;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.common.util.MinioUtil;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.feign.PmsFeignService;
import com.dongd.crm.feign.SearchFeignService;
import com.dongd.crm.mapper.StrategyMapper;
import com.dongd.crm.pojo.entity.*;
import com.dongd.crm.pojo.qo.StrategyMineQo;
import com.dongd.crm.pojo.qo.StrategyQo;
import com.dongd.crm.pojo.qo.StrategyTopicQo;
import com.dongd.crm.pojo.vo.StrategyAuditVo;
import com.dongd.crm.pojo.vo.StrategyDetailVo;
import com.dongd.crm.pojo.vo.StrategyHistoryVo;
import com.dongd.crm.pojo.vo.StrategyVo;
import com.dongd.crm.service.*;
import com.dongd.crm.util.AiUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.dongd.common.constant.SystemConstant.ROLL_PAGE_SIZE;

/**
 * <p>
 * 攻略 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StrategyServiceImpl extends ServiceImpl<StrategyMapper, Strategy> implements IStrategyService {

    private final StrategyMapper strategyMapper;
    private final StringRedisTemplate template;
    private final MinioUtil minioUtil;
    private final AiUtil aiUtil;
    private final InterestService interestService;
    private final PmsFeignService pmsFeignService;
    private final IPictureService pictureService;
    private final TopicVectorService topicVectorService;
    private final ITopicService topicService;
    private final SearchFeignService searchFeignService;
    private final IMemberService memberService;
    private final IFollowService followService;
    private final CacheVersionUtil cacheVersionUtil;
    private final InteractionCacheService interactionCacheService;

    private static final ExecutorService EXECUTOR_SERVICE = Executors.newFixedThreadPool(20);

    /** 互动权重：收藏 > 点赞 > 评论 */
    private static final double WEIGHT_LIKE = 3.0;
    private static final double WEIGHT_FAVORITE = 4.0;
    private static final double WEIGHT_COMMENT = 2.0;

    /** 时间衰减：以 30 天为单位、1.2 次幂平滑衰减，避免新攻略无曝光、老爆款长期霸榜 */
    private static final double FRESHNESS_DECAY_DAYS = 30.0;
    private static final double FRESHNESS_DECAY_POWER = 1.2;

    /** 个性化：兴趣分类加权上限、已浏览攻略降权系数 */
    private static final double INTEREST_BOOST_FACTOR = 0.6;
    private static final double VIEWED_SUPPRESS_FACTOR = 0.45;

    /** 多样性：同一作者在同一召回层最多出现次数 */
    private static final int AUTHOR_REPEAT_LIMIT = 2;

    /** 探索温度：越大越随机；按 (1+score)^(1/T) 做加权随机采样，刷新时顺序会变化但优质内容仍靠前 */
    private static final double RECOMMEND_EXPLORE_TEMPERATURE = 1.2;

    /** 各召回层候选上限 */
    private static final int SAME_PRODUCT_CANDIDATE_LIMIT = 200;
    private static final int SAME_CATEGORY_CANDIDATE_LIMIT = 100;
    private static final int GLOBAL_CANDIDATE_LIMIT = 100;
    private static final int HOT_COVER_LIMIT = 9;

    /** 用户推荐画像：分类兴趣权重 + 近期浏览过的攻略 */
    private record UserPreference(Map<Long, Double> interest, Set<Long> viewedStrategyIds) {
        static final UserPreference EMPTY = new UserPreference(Map.of(), Set.of());
    }

    @Override
    public List<StrategyVo> rollPageRecommend(Long lastStrategyId) {
        List<Long> categoryIds = new ArrayList<>();

        if (UserHolder.getUserId() == null) {
            List<CategoryDto> categoryDTOList = pmsFeignService.listLevelOne().getData();
            Collections.shuffle(categoryDTOList);
            categoryIds = new ArrayList<>(
                    categoryDTOList.stream()
                            .map(CategoryDto::getId)
                            .limit(5)
                            .toList());
        } else {
            List<CategoryDto> levelOne = pmsFeignService.listLevelOne().getData();
            if (CollUtil.isNotEmpty(levelOne)) {
                Map<Object, Object> existing = template.opsForHash().entries(RedisConstant.INTEREST + UserHolder.getUserId());
                Map<String, String> missing = new HashMap<>();
                levelOne.stream()
                        .map(CategoryDto::getId)
                        .map(Object::toString)
                        .filter(id -> !existing.containsKey(id))
                        .forEach(id -> missing.put(id, String.valueOf(0.01)));
                if (!missing.isEmpty()) {
                    template.opsForHash().putAll(RedisConstant.INTEREST + UserHolder.getUserId(), missing);
                }
            }
            Map<Object, Object> map = template.opsForHash().entries(RedisConstant.INTEREST + UserHolder.getUserId());
            List<String> categoryList = map.keySet().stream().map(value -> (String) value).sorted().toList();
            List<String> dataList = new ArrayList<>();
            categoryList.forEach(typeId -> dataList.add(map.get(typeId).toString()));

            double sum = 0;
            List<Double> interest = new ArrayList<>();
            interest.add(0.0);
            for (int i = 0; i < dataList.size(); i++) {
                Double value = Double.parseDouble(dataList.get(i));
                sum += value;
                if (i == 0) {
                    interest.add(value);
                    continue;
                }
                Double last = Double.parseDouble(dataList.get(i - 1));
                Double result = value + last;
                interest.add(result);
            }

            for (int j = 0; j < 5; j++) {
                double target = RandomUtil.randomDouble(sum);
                for (int i = 0; i < categoryList.size(); i++) {
                    if (target <= interest.get(i + 1)) {
                        categoryIds.add(Long.parseLong(categoryList.get(i)));
                        break;
                    }
                }
            }
            categoryIds = CollUtil.distinct(categoryIds);
        }

        Strategy strategy = lambdaQuery()
                .eq(Strategy::getStatus, 0)
                .orderByDesc(Strategy::getId)
                .last("limit 1")
                .one();
        if (strategy == null) {
            return Collections.emptyList();
        }
        long number = RandomUtil.randomLong(1, strategy.getId() + 1);

        StrategyQo strategyQo = new StrategyQo();
        strategyQo.setRandom(number);
        strategyQo.setLastStrategyId(lastStrategyId);
        strategyQo.setStatus((byte) 0);
        strategyQo.setCategoryIds(categoryIds);
        strategyQo.setRollPageSize(ROLL_PAGE_SIZE);
        strategyQo.setCreateTime(LocalDateTime.now().minusYears(SystemConstant.STRATEGY_MONTH_LIMIT));

        List<StrategyVo> strategyVOList = strategyMapper.rollPageByCateId(strategyQo);
        excessPictures(strategyVOList);

        return strategyVOList;
    }

    private void excessPictures(List<StrategyVo> strategyVOList) {
        if (CollUtil.isEmpty(strategyVOList))
            return;
        List<Long> picIds = strategyVOList
                .stream()
                .map(strategyVo -> parseFirstPictureId(strategyVo.getPicSequence()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(picIds)) {
            return;
        }
        List<Picture> pictures = pictureService.listByIds(picIds);
        Map<Long, String> pictureMap = pictures.stream()
                .collect(Collectors.toMap(Picture::getId, Picture::getUrl, (a, b) -> a));
        strategyVOList.forEach(strategyVo ->
                strategyVo.setCover(pictureMap.get(parseFirstPictureId(strategyVo.getPicSequence()))));
    }

    private Long parseFirstPictureId(String picSequence) {
        if (StrUtil.isBlank(picSequence)) {
            return null;
        }
        String first = picSequence.contains(",")
                ? picSequence.substring(0, picSequence.indexOf(","))
                : picSequence;
        try {
            return Long.parseLong(first.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public List<StrategyVo> rollPageFavorite(LocalDateTime lastTime) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Collections.emptyList();
        }
        interactionCacheService.ensureFavoriteStrategyLoaded(userId);
        long cursor = lastTime == null
                ? Long.MAX_VALUE
                : lastTime.toInstant(ZoneOffset.UTC).toEpochMilli();
        List<StrategyVo> result = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();
        int pageSize = 10;
        int batchSize = 20;
        while (result.size() < pageSize) {
            Set<ZSetOperations.TypedTuple<String>> tuples =
                    interactionCacheService.rangeFavoriteStrategyWithScores(userId, cursor, batchSize);
            if (CollUtil.isEmpty(tuples)) {
                break;
            }
            Map<Long, LocalDateTime> timeMap = new LinkedHashMap<>();
            List<Long> ids = new ArrayList<>();
            Long minScore = null;
            for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                if (tuple == null || tuple.getValue() == null || tuple.getScore() == null) {
                    continue;
                }
                Long id = null;
                try {
                    id = Long.parseLong(tuple.getValue());
                } catch (NumberFormatException ignored) {
                }
                if (id == null || !seenIds.add(id)) {
                    continue;
                }
                ids.add(id);
                long score = tuple.getScore().longValue();
                timeMap.put(id, InteractionCacheService.toLocalDateTime(score));
                if (minScore == null || score < minScore) {
                    minScore = score;
                }
            }
            if (!ids.isEmpty()) {
                List<StrategyVo> strategies = strategyMapper.listByIds(ids);
                Map<Long, StrategyVo> strategyMap = strategies.stream()
                        .collect(Collectors.toMap(StrategyVo::getId, v -> v, (a, b) -> a));
                for (Long id : ids) {
                    if (result.size() >= pageSize) {
                        break;
                    }
                    StrategyVo strategyVo = strategyMap.get(id);
                    if (strategyVo == null) {
                        continue;
                    }
                    strategyVo.setFavoriteTime(timeMap.get(id));
                    result.add(strategyVo);
                }
            }
            if (tuples.size() < batchSize || minScore == null || minScore <= 0) {
                break;
            }
            long nextCursor = minScore - 1;
            if (nextCursor >= cursor) {
                break;
            }
            cursor = nextCursor;
        }
        excessPictures(result);
        return result;
    }

    @Override
    public List<StrategyVo> rollPageByTopicId(StrategyTopicQo strategyTopicQo) {
        List<StrategyVo> strategyVOList = strategyMapper.rollPageByTopicId(strategyTopicQo);
        excessPictures(strategyVOList);
        return strategyVOList;
    }

    @Override
    public Result<Void> updateStrategy(StrategyDto strategyDto) {
        Strategy strategy = getById(strategyDto.getId());

        if (strategy == null)
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        else if (!Objects.requireNonNull(UserHolder.getUserId()).equals(strategy.getMemberId()))
            return Result.error(SystemConstant.VIDEO_NOT_YOURS);
        else if (Integer.valueOf(1).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIOLATION_NO_CHANGE);
        else if (Integer.valueOf(2).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIDEO_BEING_AUTHED);

        int oldStatus = strategy.getStatus();
        BeanUtil.copyProperties(strategyDto, strategy, "id", "status", "memberId", "memberName", "memberAvatar",
                "likeCount", "commentCount", "favoriteCount", "violationReason", "createTime");

        if (strategy.getProductId() != null) {
            ProductDto productDto = pmsFeignService.getProductById(strategy.getProductId()).getData();
            if (productDto != null && productDto.getCategoryId() != null)
                strategy.setCategoryId(productDto.getCategoryId());
        }

        // 已发布的攻略修改后需要重新进入编辑/审核流程
        if (oldStatus == 0) {
            strategy.setStatus(3);
            strategy.setViolationReason(null);
            Db.lambdaUpdate(Member.class)
                    .eq(Member::getId, strategy.getMemberId())
                    .setIncrBy(Member::getStrategyCount, -1)
                    .update();
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + strategy.getMemberId());
        }
        updateById(strategy);
        return Result.success();
    }

    @Override
    public Result<Map<String, Object>> uploadPicture(MultipartFile file, Long strategyId) {
        if (file == null)
            return Result.error();

        Strategy strategy = getById(strategyId);

        if (strategy == null)
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        else if (!Objects.requireNonNull(UserHolder.getUserId()).equals(strategy.getMemberId()))
            return Result.error(SystemConstant.VIDEO_NOT_YOURS);
        else if (Integer.valueOf(2).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIDEO_BEING_AUTHED);
        else if (Integer.valueOf(1).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIOLATION_NO_CHANGE);
        else if (Integer.valueOf(0).equals(strategy.getStatus()))
            return Result.error(SystemConstant.NO_MODIFYING_PUBLISHED);

        String url = minioUtil.upload(file);

        Picture picture = new Picture(null, strategyId, url, UserHolder.getUserId());
        pictureService.save(picture);

        Map<String, Object> map = new HashMap<>();
        map.put("url", url);
        map.put("pictureId", picture.getId());
        return Result.success(map);
    }

    @Override
    public Result<List<Topic>> recommendTopics(Long pictureId) {
        if (pictureId == null) {
            return Result.error("图片不能为空");
        }
        Picture picture = pictureService.getById(pictureId);
        if (picture == null) {
            return Result.error("图片不存在");
        }
        Strategy strategy = getById(picture.getStrategyId());
        if (strategy == null) {
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        }
        if (!Objects.equals(UserHolder.getUserId(), strategy.getMemberId())) {
            return Result.error(SystemConstant.VIDEO_NOT_YOURS);
        }
        try {
            String text = aiUtil.transPhoto2Text(picture.getUrl());
            if (StrUtil.isBlank(text)) {
                return Result.success(List.of());
            }
            log.info("图片关键字提取: {}", text);
            List<Map<String, Object>> list = topicVectorService.search(text);
            if (CollUtil.isEmpty(list)) {
                return Result.success(List.of());
            }
            List<Long> topicIds = list.stream()
                    .map(item -> item.get("topicId"))
                    .filter(Objects::nonNull)
                    .map(id -> Long.parseLong(id.toString()))
                    .toList();
            if (CollUtil.isEmpty(topicIds)) {
                return Result.success(List.of());
            }
            return Result.success(topicService.listByIds(topicIds));
        } catch (Exception e) {
            // 话题推荐失败不应影响图片上传结果
            log.warn("攻略图片话题推荐失败: pictureId={}", pictureId, e);
            return Result.success(List.of());
        }
    }

    @Override
    @Transactional
    public Result<Long> addStrategy() {
        Strategy strategy = lambdaQuery()
                .eq(Strategy::getStatus, (byte) 3)
                .eq(Strategy::getMemberId, UserHolder.getUserId())
                .one();
        if (strategy != null) {
            removeById(strategy.getId());
            pictureService.lambdaUpdate()
                    .eq(Picture::getStrategyId, strategy.getId())
                    .remove();
        }

        strategy = new Strategy();
        Member member = memberService.getById(UserHolder.getUserId());
        strategy.setMemberId(member.getId());
        strategy.setMemberName(member.getNickname());
        strategy.setMemberAvatar(member.getAvatar());
        save(strategy);

        return Result.success(strategy.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> removeStrategyById(Long strategyId) {
        Strategy strategy = getById(strategyId);
        if (strategy == null || !Objects.equals(strategy.getMemberId(), UserHolder.getUserId()))
            return Result.error();

        deleteOwnedStrategies(List.of(strategy));
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> removeStrategyByIds(List<Long> strategyIds) {
        if (CollUtil.isEmpty(strategyIds)) {
            return Result.error("请选择要删除的攻略");
        }
        Long userId = UserHolder.getUserId();
        List<Long> distinctIds = strategyIds.stream().filter(Objects::nonNull).distinct().toList();
        List<Strategy> strategies = distinctIds.isEmpty()
                ? Collections.emptyList()
                : listByIds(distinctIds).stream()
                .filter(strategy -> Objects.equals(strategy.getMemberId(), userId))
                .toList();
        if (CollUtil.isEmpty(strategies)) {
            return Result.error("没有可删除的攻略");
        }

        deleteOwnedStrategies(strategies);
        return Result.success();
    }

    /**
     * 批量删除已校验归属的攻略及其关联数据。
     * 数据库操作按集合批量执行，并仅使用本地事务；
     * Redis 清理在事务提交后执行，MinIO 与搜索索引同步异步执行，避免阻塞删除接口。
     */
    private void deleteOwnedStrategies(List<Strategy> strategies) {
        if (CollUtil.isEmpty(strategies)) {
            return;
        }
        List<Long> strategyIds = strategies.stream()
                .map(Strategy::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (strategyIds.isEmpty()) {
            return;
        }

        List<Picture> pictures = pictureService.lambdaQuery()
                .in(Picture::getStrategyId, strategyIds)
                .list();
        List<String> objectNames = new ArrayList<>();
        if (CollUtil.isNotEmpty(pictures)) {
            pictures.stream()
                    .map(Picture::getUrl)
                    .filter(Objects::nonNull)
                    .map(url -> url.contains("/") ? url.substring(url.lastIndexOf("/") + 1) : url)
                    .distinct()
                    .forEach(objectNames::add);
        }
        pictureService.lambdaUpdate()
                .in(Picture::getStrategyId, strategyIds)
                .remove();

        Map<Long, Long> memberDecrement = strategies.stream()
                .filter(strategy -> Integer.valueOf(0).equals(strategy.getStatus()))
                .filter(strategy -> strategy.getMemberId() != null)
                .collect(Collectors.groupingBy(Strategy::getMemberId, Collectors.counting()));
        memberDecrement.forEach((memberId, count) -> {
            memberService.lambdaUpdate()
                    .eq(Member::getId, memberId)
                    .setIncrBy(Member::getStrategyCount, -count)
                    .update();
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + memberId);
        });

        // 清理评论、回复、收藏中的相关记录
        List<Long> commentIds = Db.lambdaQuery(StrategyComment.class)
                .in(StrategyComment::getStrategyId, strategyIds)
                .list()
                .stream()
                .map(StrategyComment::getId)
                .toList();
        if (CollUtil.isNotEmpty(commentIds)) {
            Db.lambdaUpdate(StrategyReply.class)
                    .in(StrategyReply::getCommentId, commentIds)
                    .remove();
            Db.lambdaUpdate(StrategyComment.class)
                    .in(StrategyComment::getStrategyId, strategyIds)
                    .remove();
        }
        Db.lambdaUpdate(FavoriteStrategy.class)
                .in(FavoriteStrategy::getStrategyId, strategyIds)
                .remove();

        removeByIds(strategyIds);

        // 整理 Redis 发布/收件箱与元数据缓存清理所需的数据
        Map<Long, List<Long>> strategiesByMember = strategies.stream()
                .filter(strategy -> strategy.getMemberId() != null)
                .collect(Collectors.groupingBy(Strategy::getMemberId,
                        Collectors.mapping(Strategy::getId, Collectors.toList())));
        Map<Long, List<Long>> fansByAuthor = new HashMap<>();
        if (!strategiesByMember.isEmpty()) {
            followService.lambdaQuery()
                    .in(Follow::getFollowId, strategiesByMember.keySet())
                    .list()
                    .forEach(follow -> fansByAuthor
                            .computeIfAbsent(follow.getFollowId(), key -> new ArrayList<>())
                            .add(follow.getMemberId()));
        }

        Runnable cacheCleanup = () -> {
            try {
                List<String> metaKeys = strategyIds.stream()
                        .flatMap(id -> Stream.of(
                                RedisConstant.FAVORITE_STRATEGY_META + id,
                                RedisConstant.LIKE_TARGET_META + "1:" + id))
                        .toList();
                template.delete(metaKeys);
            } catch (Exception e) {
                log.warn("清理攻略元数据缓存失败: strategyIds={}, {}", strategyIds, e.getMessage());
            }
            try {
                Map<String, Set<Long>> zsetRemovals = new HashMap<>();
                strategiesByMember.forEach((memberId, ids) ->
                        zsetRemovals.computeIfAbsent(RedisConstant.PUBLISHER + memberId, key -> new HashSet<>())
                                .addAll(ids));
                strategiesByMember.forEach((authorId, ids) -> {
                    for (Long fanId : fansByAuthor.getOrDefault(authorId, Collections.emptyList())) {
                        zsetRemovals.computeIfAbsent(RedisConstant.RECEIVER + fanId, key -> new HashSet<>())
                                .addAll(ids);
                    }
                });
                if (!zsetRemovals.isEmpty()) {
                    template.executePipelined((RedisCallback<?>) connection -> {
                        zsetRemovals.forEach((key, ids) -> {
                            byte[][] values = ids.stream()
                                    .map(String::valueOf)
                                    .map(value -> value.getBytes(StandardCharsets.UTF_8))
                                    .toArray(byte[][]::new);
                            connection.zRem(key.getBytes(StandardCharsets.UTF_8), values);
                        });
                        return null;
                    });
                }
            } catch (Exception e) {
                log.warn("清理攻略发布/收件箱缓存失败: strategyIds={}, {}", strategyIds, e.getMessage());
            }
        };

        Runnable externalCleanup = () -> {
            if (!objectNames.isEmpty()) {
                try {
                    minioUtil.remove(objectNames);
                } catch (Exception e) {
                    log.error("删除攻略图片失败: strategyIds={}", strategyIds, e);
                }
            }
            try {
                searchFeignService.removeByIds(strategyIds);
            } catch (Exception e) {
                log.error("删除攻略同步搜索索引异常: strategyIds={}", strategyIds, e);
            }
        };

        Runnable afterCommitTask = () -> {
            cacheCleanup.run();
            EXECUTOR_SERVICE.submit(externalCleanup);
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    afterCommitTask.run();
                }
            });
        } else {
            afterCommitTask.run();
        }
    }

    @Override
    public Result<Void> publish(Long strategyId) {
        Strategy strategy = getById(strategyId);

        if (strategy == null)
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        else if (!strategy.getMemberId().equals(UserHolder.getUserId()))
            return Result.error(SystemConstant.VIDEO_NOT_YOURS);

        if (Integer.valueOf(0).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIDEO_ALREADY_PUBLISHED);
        else if (Integer.valueOf(1).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIOLATION_NO_PUBLISH);
        else if (Integer.valueOf(2).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIDEO_ALREADY_AUTHING);
        else if (StrUtil.isBlank(strategy.getTitle()))
            return Result.error(SystemConstant.TITLE_EMPTY);
        else if (StrUtil.isBlank(strategy.getContent()))
            return Result.error(SystemConstant.CONTENT_EMPTY);
        else if (strategy.getCategoryId() == null)
            return Result.error(SystemConstant.TYPE_EMPTY);

        strategy.setStatus(2);
        updateById(strategy);

        EXECUTOR_SERVICE.submit(() -> {
            try {
                List<String> urls = pictureService.lambdaQuery()
                        .eq(Picture::getStrategyId, strategyId)
                        .list()
                        .stream()
                        .map(Picture::getUrl)
                        .toList();

                if (!aiUtil.textAuth(strategy.getTitle())) {
                    strategy.setStatus(1);
                    strategy.setViolationReason(0);
                } else if (!aiUtil.textAuth(strategy.getContent())) {
                    strategy.setStatus(1);
                    strategy.setViolationReason(2);
                } else if (strategy.getTopicId() == null && StrUtil.isNotBlank(strategy.getTopicName())
                        && !aiUtil.textAuth(strategy.getTopicName())) {
                    strategy.setStatus(1);
                    strategy.setViolationReason(0);
                } else if (!aiUtil.imagesAuth(urls)) {
                    strategy.setStatus(1);
                    strategy.setViolationReason(1);
                } else {
                    strategy.setStatus(0);
                    strategy.setViolationReason(null);
                }

                if (Integer.valueOf(0).equals(strategy.getStatus())) {
                    Db.lambdaUpdate(Member.class)
                            .eq(Member::getId, strategy.getMemberId())
                            .setIncrBy(Member::getStrategyCount, 1)
                            .update();
                    cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + strategy.getMemberId());

                    long now = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
                    Member member = Db.getById(strategy.getMemberId(), Member.class);
                    if (member == null || (member.getFanCount() != null && member.getFanCount() > 10000)) return;

                    List<Long> fansIds = followService.lambdaQuery()
                            .eq(Follow::getFollowId, strategy.getMemberId())
                            .list()
                            .stream()
                            .map(Follow::getMemberId)
                            .collect(Collectors.toCollection(ArrayList::new));
                    fansIds.add(strategy.getMemberId());

                    template.executePipelined((RedisCallback<?>) connection -> {
                                template.opsForZSet().add(
                                        RedisConstant.PUBLISHER + strategy.getMemberId(),
                                        strategy.getId().toString(),
                                        now
                                );
                                fansIds.forEach(fanId ->
                                        connection.zAdd(
                                                (RedisConstant.RECEIVER + fanId).getBytes(),
                                                now,
                                                (strategy.getId().toString()).getBytes()
                                        )
                                );
                                return null;
                            }
                    );
                }
            } catch (Exception e) {
                log.error("攻略审核异常: strategyId={}", strategyId, e);
                // 审核异常（非内容违规）时回退为编辑中，避免永久停留在审核中
                strategy.setStatus(3);
                strategy.setViolationReason(null);
            } finally {
                lambdaUpdate()
                        .eq(Strategy::getId, strategyId)
                        .set(Strategy::getStatus, strategy.getStatus())
                        .set(Strategy::getViolationReason, strategy.getViolationReason())
                        .set(Integer.valueOf(0).equals(strategy.getStatus()), Strategy::getCreateTime, LocalDateTime.now())
                        .update();
            }
            if (Integer.valueOf(0).equals(strategy.getStatus())) {
                try {
                    Result<Void> searchResult = searchFeignService.createStrategy(strategyId);
                    if (searchResult == null || !"200".equals(searchResult.getCode())) {
                        log.error("攻略同步搜索索引失败: strategyId={}, message={}",
                                strategyId, searchResult == null ? "null" : searchResult.getMessage());
                    }
                } catch (Exception e) {
                    log.error("攻略同步搜索索引异常: strategyId={}", strategyId, e);
                }
                log.info("策略审核成功: {}", strategyId);
            }
        });

        return Result.success();
    }

    @Override
    public Result<Void> deletePicture(String url, Long strategyId) {
        Strategy strategy = getById(strategyId);

        if (strategy == null)
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        else if (!Objects.equals(UserHolder.getUserId(), strategy.getMemberId()))
            return Result.error(SystemConstant.VIDEO_NOT_YOURS);
        else if (Integer.valueOf(2).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIDEO_BEING_AUTHED);
        else if (Integer.valueOf(1).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIOLATION_NO_CHANGE);
        else if (Integer.valueOf(0).equals(strategy.getStatus()))
            return Result.error(SystemConstant.NO_MODIFYING_PUBLISHED);

        if (StrUtil.isBlank(url)) {
            return Result.error("图片地址不能为空");
        }
        boolean removed = pictureService.lambdaUpdate()
                .eq(Picture::getStrategyId, strategyId)
                .eq(Picture::getUrl, url)
                .remove();
        if (removed) {
            minioUtil.remove(url.substring(url.lastIndexOf("/") + 1));
        }

        return Result.success();
    }

    @Override
    public List<StrategyVo> rollPageByCategoryId(Long categoryId, Long lastStrategyId) {
        StrategyQo strategyQo = new StrategyQo();
        strategyQo.setCategoryIds(List.of(categoryId));
        strategyQo.setLastStrategyId(lastStrategyId);
        strategyQo.setStatus((byte) 0);
        strategyQo.setRollPageSize(ROLL_PAGE_SIZE);
        List<StrategyVo> strategyVOList = strategyMapper.rollPageByCateId(strategyQo);
        excessPictures(strategyVOList);
        return strategyVOList;
    }

    @Override
    public void initReceiver() {
        if (UserHolder.getUserId() == null)
            return;
        List<Long> followIds = strategyMapper.listFollowIdsWhoNeed2BePull(UserHolder.getUserId());
        List<Object> results = template.executePipelined((RedisCallback<?>) connection -> {
            followIds.forEach(followId -> {
                connection.zRevRangeByScoreWithScores(
                        (RedisConstant.PUBLISHER + followId).getBytes(),
                        LocalDateTime.now().minusMonths(6).toInstant(ZoneOffset.UTC).toEpochMilli(),
                        LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()
                );
            });
            return null;
        });

        Set<ZSetOperations.TypedTuple<String>> typedTuples = new HashSet<>();
        for (Object tuples : results) {
            if (tuples instanceof Set<?>) {
                @SuppressWarnings("unchecked")
                Set<ZSetOperations.TypedTuple<String>> typedTupleSet = (Set<ZSetOperations.TypedTuple<String>>) tuples;
                typedTuples.addAll(typedTupleSet);
            }
        }

        template.executePipelined((RedisCallback<?>) connection -> {
            typedTuples.forEach(typedTuple ->
                    connection.zAdd(
                            (RedisConstant.RECEIVER + UserHolder.getUserId()).getBytes(),
                            Objects.requireNonNull(typedTuple.getScore()),
                            Objects.requireNonNull(typedTuple.getValue()).getBytes()
                    )
            );
            return null;
        });
    }

    @Override
    public List<StrategyVo> rollPageByMemberId(Long memberId, LocalDateTime lastCreateTime) {
        List<StrategyVo> strategyVOList = strategyMapper.rollPageByMemberId(memberId, lastCreateTime);
        excessPictures(strategyVOList);
        return strategyVOList;
    }

    @Override
    public List<StrategyVo> rollPageMine(String sortType, String order, LocalDateTime lastCreateTime, Long lastLikeCount, Long lastId, Long memberId) {
        Long targetMemberId = memberId != null ? memberId : UserHolder.getUserId();
        if (targetMemberId == null) {
            return Collections.emptyList();
        }
        StrategyMineQo qo = new StrategyMineQo();
        qo.setMemberId(targetMemberId);
        qo.setSortType("like".equalsIgnoreCase(sortType) ? "like" : "time");
        qo.setOrder("asc".equalsIgnoreCase(order) ? "asc" : "desc");
        qo.setLastCreateTime(lastCreateTime);
        qo.setLastLikeCount(lastLikeCount);
        qo.setLastId(lastId);
        qo.setLimit(ROLL_PAGE_SIZE);
        List<StrategyVo> strategyVOList = strategyMapper.rollPageMine(qo);
        excessPictures(strategyVOList);
        return strategyVOList;
    }

    @Override
    public Result<StrategyDetailVo> getDetail(Long strategyId) {
        Long memberId = UserHolder.getUserId();
        StrategyDetailVo strategyDetailVo = strategyMapper.getDetail(strategyId, memberId);

        if (strategyDetailVo == null)
            return Result.error(SystemConstant.VIDEO_DISAPPEAR);

        // 非公开状态（审核中/违规/草稿）仅作者本人或管理员可查看
        if (strategyDetailVo.getStatus() == null || strategyDetailVo.getStatus() != (byte) 0) {
            boolean isOwner = memberId != null && memberId.equals(strategyDetailVo.getMemberId());
            if (!isOwner && !"admin".equals(UserHolder.getUserType())) {
                return Result.error(SystemConstant.VIDEO_DISAPPEAR);
            }
        }

        boolean isLike = false;
        boolean favorite = false;
        if (memberId != null) {
            Double score = template.opsForZSet().score(RedisConstant.LIKE_STRATEGY + memberId, strategyId.toString());
            isLike = score != null;
            favorite = interactionCacheService.isFavoriteStrategy(memberId, strategyId);
        }
        strategyDetailVo.setIsLike(isLike);
        strategyDetailVo.setIsFavorite(favorite);

        if (strategyDetailVo.getCategoryId() != null) {
            CategoryDto categoryDto = pmsFeignService.getById(strategyDetailVo.getCategoryId()).getData();
            if (categoryDto != null) {
                strategyDetailVo.setCategoryName(categoryDto.getName());
            }
        }

        if (strategyDetailVo.getProductId() != null) {
            ProductDto productDto = pmsFeignService.getProductById(strategyDetailVo.getProductId()).getData();
            if (productDto != null) {
                strategyDetailVo.setProductName(productDto.getName());
                strategyDetailVo.setProductImage(productDto.getCover());
            } else {
                strategyDetailVo.setProductId(null);
            }
        }

        if (StrUtil.isNotBlank(strategyDetailVo.getPicSequence())) {
            List<Long> picIds = Arrays.stream(strategyDetailVo.getPicSequence().split(","))
                    .map(String::trim)
                    .filter(StrUtil::isNotBlank)
                    .map(Long::parseLong)
                    .toList();
            if (CollUtil.isNotEmpty(picIds)) {
                strategyDetailVo.setPictures(pictureService.listByIds(picIds).stream()
                        .collect(Collectors.toMap(Picture::getId, Picture::getUrl, (a, b) -> a))
                        .entrySet().stream()
                        // 按 picSequence 中的顺序返回图片
                        .sorted(Comparator.comparingInt(e -> picIds.indexOf(e.getKey())))
                        .map(Map.Entry::getValue)
                        .toList());
            }
        }
        if (strategyDetailVo.getPictures() == null) {
            strategyDetailVo.setPictures(Collections.emptyList());
        }

        if (memberId != null) {
            try {
                template.opsForZSet().add(
                        RedisConstant.HISTORY + memberId,
                        strategyId.toString(),
                        LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()
                );
                template.expire(RedisConstant.HISTORY + memberId, RedisConstant.EXPIRE_HISTORY, TimeUnit.DAYS);
                Boolean result = template.opsForValue().setIfAbsent(
                        RedisConstant.LOCK_VIEW + memberId + "/" + strategyId,
                        "",
                        1,
                        TimeUnit.HOURS
                );
                if (!Boolean.FALSE.equals(result) && strategyDetailVo.getStatus() != null && strategyDetailVo.getStatus() == (byte) 0) {
                    interestService.interestUpdate(strategyDetailVo.getCategoryId(), memberId, 0.01);
                }
            } catch (Exception e) {
                log.warn("记录攻略浏览历史失败: {}", e.getMessage());
            }
        }

        return Result.success(strategyDetailVo);
    }

    @Override
    public Result<StrategyAuditVo> getAuditStatus(Long strategyId) {
        Strategy strategy = getById(strategyId);
        if (strategy == null) {
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        }
        Long userId = UserHolder.getUserId();
        boolean isOwner = userId != null && userId.equals(strategy.getMemberId());
        if (!isOwner && !"admin".equals(UserHolder.getUserType())) {
            return Result.error(SystemConstant.VIDEO_NOT_YOURS);
        }
        return Result.success(new StrategyAuditVo(strategy.getStatus(), strategy.getViolationReason()));
    }

    @Override
    public List<StrategyHistoryVo> rollPageHistory(Long lastTime) {
        long time = lastTime == null ? LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli() : lastTime;
        int offset = lastTime == null ? 0 : 1;
        Set<ZSetOperations.TypedTuple<String>> typedTuples = template.opsForZSet()
                .reverseRangeByScoreWithScores(RedisConstant.HISTORY + UserHolder.getUserId(), 0, time, offset, ROLL_PAGE_SIZE);

        if (CollUtil.isEmpty(typedTuples))
            return Collections.emptyList();

        Map<Long, LocalDateTime> timeMap = new LinkedHashMap<>();
        List<Long> strategyIds = new ArrayList<>();
        for (ZSetOperations.TypedTuple<String> typedTuple : typedTuples) {
            Long strategyId = Long.parseLong(Objects.requireNonNull(typedTuple.getValue()));
            strategyIds.add(strategyId);
            timeMap.put(strategyId, LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(Objects.requireNonNull(typedTuple.getScore()).longValue()),
                    ZoneId.ofOffset("UTC", ZoneOffset.UTC)));
        }

        List<StrategyVo> strategyVOList = baseMapper.listByIds(strategyIds);
        excessPictures(strategyVOList);
        Map<Long, StrategyVo> strategyMap = strategyVOList.stream()
                .collect(Collectors.toMap(StrategyVo::getId, v -> v, (a, b) -> a));
        List<StrategyHistoryVo> strategyHistoryVOList = new ArrayList<>();
        for (Long strategyId : strategyIds) {
            StrategyVo strategyVo = strategyMap.get(strategyId);
            if (strategyVo == null) {
                continue;
            }
            StrategyHistoryVo historyVo = BeanUtil.copyProperties(strategyVo, StrategyHistoryVo.class);
            historyVo.setViewTime(timeMap.get(strategyId));
            strategyHistoryVOList.add(historyVo);
        }

        return strategyHistoryVOList;
    }

    @Override
    public void clearHistory() {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return;
        }
        template.delete(RedisConstant.HISTORY + userId);
    }

    @Override
    public Result<List<String>> getHotStrategyCoversByProductId(Long productId) {
        List<StrategyVo> recommendList = buildProductRecommendations(productId, HOT_COVER_LIMIT);
        List<StrategyVo> topList = recommendList.size() > HOT_COVER_LIMIT
                ? new ArrayList<>(recommendList.subList(0, HOT_COVER_LIMIT))
                : recommendList;
        excessPictures(topList);

        List<String> coverList = topList.stream()
                .map(StrategyVo::getCover)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .limit(HOT_COVER_LIMIT)
                .toList();

        return Result.success(coverList);
    }

    @Override
    public List<StrategyVo> rollPageByProductId(Long productId, Long lastStrategyId) {
        if (productId == null) {
            return Collections.emptyList();
        }
        String rankKey = buildProductRankKey(productId);

        // 首次加载（刷新）：重新生成带随机探索的推荐顺序，并缓存顺序供后续滚动分页复用
        if (lastStrategyId == null) {
            List<StrategyVo> ordered = buildProductRecommendations(productId, ROLL_PAGE_SIZE);
            cacheRankIds(rankKey, ordered);
            if (ordered.isEmpty()) {
                return Collections.emptyList();
            }
            List<StrategyVo> page = new ArrayList<>(
                    ordered.subList(0, Math.min(ROLL_PAGE_SIZE, ordered.size())));
            excessPictures(page);
            return page;
        }

        // 滚动加载：沿用本次会话缓存的推荐顺序，保证翻页不重复、不跳变
        List<Long> cachedIds = readRankIds(rankKey);
        if (CollUtil.isNotEmpty(cachedIds)) {
            int lastIndex = cachedIds.indexOf(lastStrategyId);
            if (lastIndex >= 0) {
                return fetchRankPage(cachedIds, lastIndex + 1);
            }
        }

        // 缓存已过期或上一条不在缓存中：重建推荐顺序并兜底定位
        List<StrategyVo> ordered = buildProductRecommendations(productId, ROLL_PAGE_SIZE);
        cacheRankIds(rankKey, ordered);
        int lastIndex = -1;
        for (int i = 0; i < ordered.size(); i++) {
            if (lastStrategyId.equals(ordered.get(i).getId())) {
                lastIndex = i;
                break;
            }
        }
        if (lastIndex >= 0) {
            return fetchRankPage(ordered.stream().map(StrategyVo::getId).toList(), lastIndex + 1);
        }
        // 上次的攻略已不在推荐候选内（被删除/下架），退化为只返回 id 更小的条目，避免重复返回
        List<Long> fallbackIds = ordered.stream()
                .map(StrategyVo::getId)
                .filter(id -> id != null && id < lastStrategyId)
                .toList();
        return fetchRankPage(fallbackIds, 0);
    }

    private String buildProductRankKey(Long productId) {
        Long userId = UserHolder.getUserId();
        return RedisConstant.STRATEGY_PRODUCT_RANK + (userId == null ? 0L : userId) + ":" + productId;
    }

    private void cacheRankIds(String rankKey, List<StrategyVo> ordered) {
        try {
            if (CollUtil.isEmpty(ordered)) {
                template.delete(rankKey);
                return;
            }
            String value = ordered.stream()
                    .map(StrategyVo::getId)
                    .filter(Objects::nonNull)
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
            template.opsForValue().set(rankKey, value,
                    RedisConstant.STRATEGY_PRODUCT_RANK_TTL, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("缓存商品攻略推荐顺序失败: key={}, error={}", rankKey, e.getMessage());
        }
    }

    private List<Long> readRankIds(String rankKey) {
        try {
            String value = template.opsForValue().get(rankKey);
            if (StrUtil.isBlank(value)) {
                return Collections.emptyList();
            }
            return Arrays.stream(value.split(","))
                    .filter(StrUtil::isNotBlank)
                    .map(Long::parseLong)
                    .toList();
        } catch (Exception e) {
            log.warn("读取商品攻略推荐顺序失败: key={}, error={}", rankKey, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 按缓存顺序批量取一页攻略，自动跳过已删除/下架的条目并向后补足。
     */
    private List<StrategyVo> fetchRankPage(List<Long> ids, int start) {
        if (CollUtil.isEmpty(ids) || start >= ids.size()) {
            return Collections.emptyList();
        }
        List<StrategyVo> page = new ArrayList<>(ROLL_PAGE_SIZE);
        int cursor = Math.max(start, 0);
        while (cursor < ids.size() && page.size() < ROLL_PAGE_SIZE) {
            int need = ROLL_PAGE_SIZE - page.size();
            int end = Math.min(ids.size(), cursor + need + 5);
            List<Long> batchIds = ids.subList(cursor, end);
            List<StrategyVo> rows = strategyMapper.listByIds(batchIds);
            Map<Long, StrategyVo> rowMap = rows == null ? Map.of() : rows.stream()
                    .collect(Collectors.toMap(StrategyVo::getId, v -> v, (a, b) -> a));
            for (Long id : batchIds) {
                StrategyVo vo = rowMap.get(id);
                if (vo != null) {
                    page.add(vo);
                    if (page.size() == ROLL_PAGE_SIZE) {
                        break;
                    }
                }
            }
            cursor = end;
        }
        excessPictures(page);
        return page;
    }

    /**
     * 构建某商品的攻略推荐列表。
     * 召回分层：同商品攻略 → 同分类攻略（同商品不足时补充）→ 全站近期攻略（兜底）；
     * 层内按 “互动热度 × 时间衰减 × 个性化” 排序，并限制同一作者重复出现。
     * 排序基准时间截断到小时，保证滚动分页在同一小时内顺序稳定。
     */
    private List<StrategyVo> buildProductRecommendations(Long productId, int limit) {
        if (productId == null) {
            return new ArrayList<>();
        }
        List<StrategyVo> merged = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();
        UserPreference preference = null;
        LocalDateTime referenceTime = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);

        // 1. 同商品攻略
        List<StrategyVo> sameProduct = queryRecommendCandidates(productId, null, SAME_PRODUCT_CANDIDATE_LIMIT);
        if (CollUtil.isNotEmpty(sameProduct)) {
            preference = loadUserPreference(UserHolder.getUserId());
            appendRanked(merged, seenIds, sameProduct, preference, referenceTime);
        }

        // 2. 同分类攻略（仅同商品不足时补充）
        if (merged.size() < limit) {
            Long categoryId = resolveProductCategoryId(productId, sameProduct);
            if (categoryId != null) {
                List<StrategyVo> sameCategory = queryRecommendCandidates(null, categoryId, SAME_CATEGORY_CANDIDATE_LIMIT);
                if (preference == null && CollUtil.isNotEmpty(sameCategory)) {
                    preference = loadUserPreference(UserHolder.getUserId());
                }
                appendRanked(merged, seenIds, sameCategory,
                        preference != null ? preference : UserPreference.EMPTY, referenceTime);
            }
        }

        // 3. 全站近期攻略兜底
        if (merged.size() < limit) {
            List<StrategyVo> globalHot = queryRecommendCandidates(null, null, GLOBAL_CANDIDATE_LIMIT);
            if (preference == null && CollUtil.isNotEmpty(globalHot)) {
                preference = loadUserPreference(UserHolder.getUserId());
            }
            appendRanked(merged, seenIds, globalHot,
                    preference != null ? preference : UserPreference.EMPTY, referenceTime);
        }

        return merged;
    }

    private List<StrategyVo> queryRecommendCandidates(Long productId, Long categoryId, int limit) {
        StrategyQo strategyQo = new StrategyQo();
        strategyQo.setStatus((byte) 0);
        strategyQo.setProductId(productId);
        if (categoryId != null) {
            strategyQo.setCategoryIds(List.of(categoryId));
        }
        strategyQo.setLimit(limit);
        List<StrategyVo> list = strategyMapper.listRecommendCandidates(strategyQo);
        return list == null ? new ArrayList<>() : list;
    }

    private Long resolveProductCategoryId(Long productId, List<StrategyVo> sameProduct) {
        if (CollUtil.isNotEmpty(sameProduct)) {
            for (StrategyVo vo : sameProduct) {
                if (vo.getCategoryId() != null) {
                    return vo.getCategoryId();
                }
            }
        }
        try {
            ProductDto productDto = pmsFeignService.getProductById(productId).getData();
            return productDto != null ? productDto.getCategoryId() : null;
        } catch (Exception e) {
            log.warn("获取商品分类失败: productId={}, error={}", productId, e.getMessage());
            return null;
        }
    }

    private void appendRanked(List<StrategyVo> target, Set<Long> seenIds, List<StrategyVo> candidates,
                              UserPreference preference, LocalDateTime referenceTime) {
        if (CollUtil.isEmpty(candidates)) {
            return;
        }
        List<StrategyVo> dedup = new ArrayList<>(candidates.size());
        for (StrategyVo candidate : candidates) {
            if (candidate.getId() != null && seenIds.add(candidate.getId())) {
                dedup.add(candidate);
            }
        }
        if (dedup.isEmpty()) {
            return;
        }
        Map<Long, Double> rankKeyMap = new HashMap<>(dedup.size());
        for (StrategyVo candidate : dedup) {
            double score = calculateRecommendScore(candidate, preference, referenceTime);
            rankKeyMap.put(candidate.getId(), randomExploreRankKey(score));
        }
        dedup.sort((a, b) -> {
            int compare = Double.compare(
                    rankKeyMap.getOrDefault(b.getId(), 0D),
                    rankKeyMap.getOrDefault(a.getId(), 0D));
            if (compare != 0) {
                return compare;
            }
            return Long.compare(b.getId(), a.getId());
        });
        target.addAll(diversifyByAuthor(dedup));
    }

    /**
     * Gumbel Top-K 加权随机采样：以 (1+score)^(1/T) 为权重随机排序，
     * 每次刷新顺序都会变化，同时质量/热度更高的攻略仍大概率排在前面。
     */
    private double randomExploreRankKey(double score) {
        double u = ThreadLocalRandom.current().nextDouble(1e-9, 1D - 1e-9);
        double gumbelNoise = -Math.log(-Math.log(u));
        return Math.log(1D + Math.max(score, 0D)) / RECOMMEND_EXPLORE_TEMPERATURE + gumbelNoise;
    }

    /**
     * 推荐分数 = 加权互动量 × 时间衰减 × 兴趣加权 × 已浏览降权
     */
    private double calculateRecommendScore(StrategyVo strategyVo, UserPreference preference, LocalDateTime referenceTime) {
        double like = strategyVo.getLikeCount() == null ? 0D : strategyVo.getLikeCount();
        double favorite = strategyVo.getFavoriteCount() == null ? 0D : strategyVo.getFavoriteCount();
        double comment = strategyVo.getCommentCount() == null ? 0D : strategyVo.getCommentCount();
        double engagement = like * WEIGHT_LIKE + favorite * WEIGHT_FAVORITE + comment * WEIGHT_COMMENT + 1D;

        double ageDays = 0D;
        if (strategyVo.getCreateTime() != null) {
            long ageSeconds = Duration.between(strategyVo.getCreateTime(), referenceTime).getSeconds();
            ageDays = Math.max(0D, ageSeconds / 86400D);
        }
        double freshness = 1D / Math.pow(1D + ageDays / FRESHNESS_DECAY_DAYS, FRESHNESS_DECAY_POWER);
        double score = engagement * freshness;

        if (strategyVo.getCategoryId() != null) {
            Double interest = preference.interest().get(strategyVo.getCategoryId());
            if (interest != null && interest > 0) {
                score *= 1D + Math.min(interest, 1D) * INTEREST_BOOST_FACTOR;
            }
        }
        if (preference.viewedStrategyIds().contains(strategyVo.getId())) {
            score *= VIEWED_SUPPRESS_FACTOR;
        }
        return score;
    }

    /**
     * 同一作者在同一召回层最多保留 AUTHOR_REPEAT_LIMIT 条，其余移到本层末尾，避免单作者刷屏。
     */
    private List<StrategyVo> diversifyByAuthor(List<StrategyVo> sorted) {
        if (sorted.size() <= AUTHOR_REPEAT_LIMIT) {
            return sorted;
        }
        Map<Long, Integer> authorCount = new HashMap<>();
        List<StrategyVo> primary = new ArrayList<>(sorted.size());
        List<StrategyVo> overflow = new ArrayList<>();
        for (StrategyVo vo : sorted) {
            Long authorId = vo.getMemberId();
            if (authorId == null) {
                primary.add(vo);
                continue;
            }
            int count = authorCount.getOrDefault(authorId, 0);
            if (count >= AUTHOR_REPEAT_LIMIT) {
                overflow.add(vo);
            } else {
                primary.add(vo);
                authorCount.put(authorId, count + 1);
            }
        }
        primary.addAll(overflow);
        return primary;
    }

    /**
     * 一次 pipeline 读取用户兴趣分类与近期浏览记录；未登录或异常时返回空画像。
     */
    private UserPreference loadUserPreference(Long userId) {
        if (userId == null) {
            return UserPreference.EMPTY;
        }
        try {
            List<Object> results = template.executePipelined((RedisCallback<?>) connection -> {
                template.opsForHash().entries(RedisConstant.INTEREST + userId);
                template.opsForZSet().reverseRange(RedisConstant.HISTORY + userId, 0, 199);
                return null;
            });
            if (CollUtil.isEmpty(results)) {
                return UserPreference.EMPTY;
            }
            Map<Long, Double> interest = new HashMap<>();
            Set<Long> viewedIds = new HashSet<>();
            if (results.get(0) instanceof Map<?, ?> map) {
                map.forEach((key, value) -> {
                    try {
                        interest.put(Long.parseLong(String.valueOf(key)), Double.parseDouble(String.valueOf(value)));
                    } catch (NumberFormatException ignored) {
                        // 忽略脏数据
                    }
                });
            }
            if (results.size() > 1 && results.get(1) instanceof Collection<?> collection) {
                for (Object item : collection) {
                    try {
                        viewedIds.add(Long.parseLong(String.valueOf(item)));
                    } catch (NumberFormatException ignored) {
                        // 忽略脏数据
                    }
                }
            }
            return new UserPreference(interest, viewedIds);
        } catch (Exception e) {
            log.warn("加载用户推荐画像失败: userId={}, error={}", userId, e.getMessage());
            return UserPreference.EMPTY;
        }
    }

    @Override
    public List<StrategyVo> pageFollow(Long current) {
        Long userId = UserHolder.getUserId();
        if (userId == null) {
            return Collections.emptyList();
        }
        long pageNo = current == null || current < 1 ? 1 : current;
        long start = (pageNo - 1) * ROLL_PAGE_SIZE;
        long end = start + ROLL_PAGE_SIZE - 1;
        Set<String> strategyIds = template.opsForZSet().reverseRange(
                RedisConstant.RECEIVER + userId,
                start,
                end
        );

        if (CollUtil.isEmpty(strategyIds))
            return Collections.emptyList();

        List<Long> orderedIds = strategyIds.stream().map(Long::parseLong).toList();
        List<Strategy> strategyList = listByIds(orderedIds);
        Map<Long, Strategy> strategyMap = strategyList.stream()
                .collect(Collectors.toMap(Strategy::getId, v -> v, (a, b) -> a));
        List<StrategyVo> strategyVOList = new ArrayList<>();
        for (Long id : orderedIds) {
            Strategy strategy = strategyMap.get(id);
            if (strategy != null && Integer.valueOf(0).equals(strategy.getStatus())) {
                strategyVOList.add(BeanUtil.copyProperties(strategy, StrategyVo.class));
            }
        }
        excessPictures(strategyVOList);

        return strategyVOList;
    }

    @Override
    public PageResult<Strategy> adminPage(Long current, Long size, String keyword, Integer status) {
        long pageNo = current == null || current < 1 ? 1 : current;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 100);
        Page<Strategy> page = lambdaQuery()
                .like(StrUtil.isNotBlank(keyword), Strategy::getTitle, keyword)
                .eq(status != null, Strategy::getStatus, status)
                .orderByDesc(Strategy::getCreateTime)
                .page(new Page<>(pageNo, pageSize));
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> adminAudit(Long strategyId, Integer status, Integer violationReason) {
        if (strategyId == null || status == null) {
            return Result.error("参数不完整");
        }
        if (status < 0 || status > 3) {
            return Result.error("状态不合法");
        }
        Strategy strategy = getById(strategyId);
        if (strategy == null) {
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        }
        lambdaUpdate()
                .eq(Strategy::getId, strategyId)
                .set(Strategy::getStatus, status)
                .set(Strategy::getViolationReason, violationReason)
                .update();
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> adminRemoveByIds(List<Long> strategyIds) {
        if (CollUtil.isEmpty(strategyIds)) {
            return Result.error("请选择要删除的攻略");
        }
        List<Long> distinctIds = strategyIds.stream().filter(Objects::nonNull).distinct().toList();
        List<Strategy> strategies = distinctIds.isEmpty() ? Collections.emptyList() : listByIds(distinctIds);
        if (CollUtil.isEmpty(strategies)) {
            return Result.error("没有可删除的攻略");
        }
        deleteOwnedStrategies(strategies);
        return Result.success();
    }

    @Override
    public List<StrategySearchDto> listAllSearchDto() {
        List<Strategy> strategyList = list();
        List<StrategySearchDto> dtoList = BeanUtil.copyToList(strategyList, StrategySearchDto.class);
        fillSearchCovers(strategyList, dtoList);
        return dtoList;
    }

    @Override
    public StrategySearchDto getOneSearchDto(Long id) {
        Strategy strategy = getById(id);
        if (strategy == null) {
            return null;
        }
        StrategySearchDto dto = BeanUtil.copyProperties(strategy, StrategySearchDto.class);
        fillSearchCovers(List.of(strategy), List.of(dto));
        return dto;
    }

    /**
     * 为搜索 DTO 填充封面（取 picSequence 中的第一张图片）
     */
    private void fillSearchCovers(List<Strategy> strategyList, List<StrategySearchDto> dtoList) {
        if (CollUtil.isEmpty(strategyList) || CollUtil.isEmpty(dtoList)) {
            return;
        }
        Map<Long, Long> firstPicIdMap = strategyList.stream()
                .map(strategy -> new AbstractMap.SimpleEntry<>(strategy.getId(), parseFirstPictureId(strategy.getPicSequence())))
                .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a));
        if (firstPicIdMap.isEmpty()) {
            return;
        }
        List<Picture> pictures = pictureService.listByIds(firstPicIdMap.values().stream().distinct().toList());
        Map<Long, String> pictureMap = pictures.stream()
                .collect(Collectors.toMap(Picture::getId, Picture::getUrl, (a, b) -> a));
        dtoList.forEach(dto -> {
            Long picId = firstPicIdMap.get(dto.getId());
            if (picId != null) {
                dto.setCover(pictureMap.get(picId));
            }
        });
    }
}
