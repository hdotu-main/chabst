package com.dongd.crm.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.constant.SystemConstant;
import com.dongd.common.pojo.dto.crm.StrategyCommentDto;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.StrategyCommentMapper;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.entity.StrategyComment;
import com.dongd.crm.pojo.entity.StrategyReply;
import com.dongd.crm.pojo.qo.StrategyCommentQo;
import com.dongd.crm.pojo.vo.StrategyCommentVo;
import com.dongd.crm.service.IStrategyCommentService;
import com.dongd.crm.service.IStrategyReplyService;
import com.dongd.crm.service.IStrategyService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * <p>
 * 攻略评论表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor
public class StrategyCommentServiceImpl extends ServiceImpl<StrategyCommentMapper, StrategyComment> implements IStrategyCommentService {

    private final StringRedisTemplate template;
    private final StrategyCommentMapper strategyCommentMapper;
    private final IStrategyService strategyService;
    private final IStrategyReplyService strategyReplyService;
    private final CacheVersionUtil cacheVersionUtil;

    @Override
    public Result<Void> add(StrategyCommentDto strategyCommentDto) {
        Long memberId = UserHolder.getUserId();

        Strategy strategy = strategyService.getById(strategyCommentDto.getStrategyId());
        if (strategy == null || !Integer.valueOf(0).equals(strategy.getStatus()))
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        strategyService.lambdaUpdate()
                .eq(Strategy::getId, strategyCommentDto.getStrategyId())
                .setIncrBy(Strategy::getCommentCount, 1)
                .update();

        LocalDateTime now = LocalDateTime.now();
        long nowValue = now.toInstant(ZoneOffset.UTC).toEpochMilli();
        StrategyComment strategyComment = new StrategyComment(
                null,
                strategyCommentDto.getStrategyId(),
                memberId,
                strategyCommentDto.getContent(),
                0L,
                now
        );
        save(strategyComment);

        // 通知对象固定为攻略作者，不能信任客户端传入的 targetId
        Long targetId = strategy.getMemberId();
        if (targetId != null && !targetId.equals(memberId)) {
            template.opsForZSet().add(
                    RedisConstant.REPLY + targetId,
                    "1/" + strategyComment.getId(),
                    nowValue
            );
            template.opsForValue().increment(RedisConstant.UNREAD_COMMENT_REPLY + targetId);
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_UNREAD_VERSION + targetId);
        }

        return Result.success();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        StrategyComment strategyComment = getById(id);
        if (strategyComment == null || !strategyComment.getMemberId().equals(UserHolder.getUserId())) {
            return;
        }
        removeById(id);
        Long count = strategyReplyService.lambdaQuery().eq(StrategyReply::getCommentId, id).count();
        strategyReplyService.lambdaUpdate().eq(StrategyReply::getCommentId, id).remove();
        strategyService.lambdaUpdate()
                .eq(Strategy::getId, strategyComment.getStrategyId())
                .setSql("comment_count = GREATEST(comment_count - " + (count + 1) + ", 0)")
                .update();

        Strategy strategy = strategyService.getById(strategyComment.getStrategyId());
        if (strategy != null) {
            template.opsForZSet().remove(
                    RedisConstant.REPLY + strategy.getMemberId(),
                    "1/" + strategyComment.getId()
            );
        }
    }

    @Override
    public List<StrategyCommentVo> rollPageComments(StrategyCommentQo strategyCommentQo) {
        Long userId = UserHolder.getUserId();
        List<StrategyCommentVo> commentVOS = strategyCommentMapper.rollPageComments(strategyCommentQo);
        Set<String> commentIds = template.opsForZSet().range(RedisConstant.LIKE_COMMENT + userId, 0, -1);
        if (CollUtil.isNotEmpty(commentVOS)) {
            commentVOS.forEach(commentVo ->
                    commentVo.setIsLike(commentIds != null && commentIds.contains(commentVo.getId().toString()))
            );
        }
        return commentVOS;
    }
}
