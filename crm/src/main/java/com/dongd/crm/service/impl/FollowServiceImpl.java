package com.dongd.crm.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.constant.SystemConstant;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.FollowMapper;
import com.dongd.crm.pojo.entity.Follow;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.service.IFollowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * <p>
 * 关注表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FollowServiceImpl extends ServiceImpl<FollowMapper, Follow> implements IFollowService {

    private final StringRedisTemplate template;
    private final CacheVersionUtil cacheVersionUtil;

    @Override
    public Result<Void> follow(Long followId) {
        Long userId = UserHolder.getUserId();
        if (followId == null || userId == null) {
            return Result.error("参数错误");
        }
        if (userId.equals(followId)) {
            return Result.error(SystemConstant.FOLLOW_SELF);
        }
        if (Db.getById(followId, Member.class) == null) {
            return Result.error(SystemConstant.USER_NOT_EXISTS);
        }

        try {
            save(new Follow(null, userId, followId, null));
            Db.lambdaUpdate(Member.class).eq(Member::getId, userId).setIncrBy(Member::getFollowCount, 1).update();
            Db.lambdaUpdate(Member.class).eq(Member::getId, followId).setIncrBy(Member::getFanCount, 1).update();
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + userId);
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + followId);

            // 将被关注者已发布攻略同步到当前用户的收件箱
            Set<ZSetOperations.TypedTuple<String>> typedTuples = template.opsForZSet()
                    .rangeByScoreWithScores(RedisConstant.PUBLISHER + followId, 0, Double.MAX_VALUE);
            if (CollUtil.isNotEmpty(typedTuples)) {
                template.opsForZSet().add(RedisConstant.RECEIVER + userId, typedTuples);
            }
            template.opsForValue().increment(RedisConstant.UNREAD_NOTICE + followId);
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_UNREAD_VERSION + followId);
            return Result.success();
        } catch (DuplicateKeyException e) {
            // 已关注则取消关注
            boolean removed = lambdaUpdate()
                    .eq(Follow::getMemberId, userId)
                    .eq(Follow::getFollowId, followId)
                    .remove();
            if (removed) {
                Db.lambdaUpdate(Member.class)
                        .eq(Member::getId, userId)
                        .setSql("follow_count = GREATEST(follow_count - 1, 0)")
                        .update();
                Db.lambdaUpdate(Member.class)
                        .eq(Member::getId, followId)
                        .setSql("fan_count = GREATEST(fan_count - 1, 0)")
                        .update();
                cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + userId);
                cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_BASIC_VERSION + followId);
            }
            return Result.success();
        } catch (Exception e) {
            log.error("关注操作失败: userId={}, followId={}", userId, followId, e);
            return Result.error("操作失败");
        }
    }
}
