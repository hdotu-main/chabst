package com.dongd.crm.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.constant.SystemConstant;
import com.dongd.common.pojo.dto.crm.StrategyReplyDto;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.common.util.PageResult;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.mapper.StrategyReplyMapper;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.entity.StrategyComment;
import com.dongd.crm.pojo.entity.StrategyReply;
import com.dongd.crm.pojo.vo.StrategyReplyVo;
import com.dongd.crm.service.IMemberService;
import com.dongd.crm.service.IStrategyCommentService;
import com.dongd.crm.service.IStrategyReplyService;
import com.dongd.crm.service.IStrategyService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 攻略回复表 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Service
@RequiredArgsConstructor(onConstructor_ = @Lazy)
public class StrategyReplyServiceImpl extends ServiceImpl<StrategyReplyMapper, StrategyReply> implements IStrategyReplyService {

    private final IStrategyCommentService strategyCommentService;
    private final IMemberService memberService;
    private final IStrategyService strategyService;
    private final StringRedisTemplate template;
    private final CacheVersionUtil cacheVersionUtil;

    @Override
    public Result<Void> add(StrategyReplyDto strategyReplyDto) {
        StrategyComment strategyComment = strategyCommentService.getById(strategyReplyDto.getStrategyCommentId());
        if (strategyComment == null) {
            return Result.error(SystemConstant.COMMENT_NOT_EXISTS);
        }
        Strategy strategy = strategyService.getById(strategyComment.getStrategyId());
        if (strategy == null) {
            return Result.error(SystemConstant.VIDEO_NOT_EXISTS);
        }

        Long currentUserId = UserHolder.getUserId();
        Long targetId = strategyReplyDto.getTargetId() != null ? strategyReplyDto.getTargetId() : strategyComment.getMemberId();
        boolean toComment = !Boolean.FALSE.equals(strategyReplyDto.getIsToComment());
        String targetName = null;
        if (!toComment) {
            Member targetMember = memberService.getById(targetId);
            targetName = targetMember != null ? targetMember.getNickname() : null;
        }

        LocalDateTime now = LocalDateTime.now();
        long nowValue = now.toInstant(ZoneOffset.UTC).toEpochMilli();
        StrategyReply strategyReply = new StrategyReply(
                null,
                strategyComment.getId(),
                currentUserId,
                targetName,
                strategyReplyDto.getContent(),
                0L,
                now);
        save(strategyReply);

        strategyService.lambdaUpdate()
                .eq(Strategy::getId, strategyComment.getStrategyId())
                .setIncrBy(Strategy::getCommentCount, 1)
                .update();

        if (targetId != null && !targetId.equals(currentUserId)) {
            template.opsForZSet().add(
                    RedisConstant.REPLY + targetId,
                    "4/" + strategyReply.getId(),
                    nowValue
            );
            template.opsForValue().increment(RedisConstant.UNREAD_COMMENT_REPLY + targetId);
            cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_UNREAD_VERSION + targetId);
        }

        return Result.success();
    }

    @Override
    @Transactional
    public Result<Void> delete(Long id) {
        StrategyReply strategyReply = getById(id);
        if (strategyReply == null || !strategyReply.getMemberId().equals(UserHolder.getUserId())) {
            return Result.success();
        }
        removeById(id);
        StrategyComment strategyComment = strategyCommentService.getById(strategyReply.getCommentId());
        if (strategyComment != null) {
            strategyService.lambdaUpdate()
                    .eq(Strategy::getId, strategyComment.getStrategyId())
                    .setSql("comment_count = GREATEST(comment_count - 1, 0)")
                    .update();
            Strategy strategy = strategyService.getById(strategyComment.getStrategyId());
            if (strategy != null) {
                template.opsForZSet().remove(
                        RedisConstant.REPLY + strategy.getMemberId(),
                        "4/" + strategyReply.getId()
                );
            }
        }

        return Result.success();
    }

    @Override
    public PageResult<StrategyReplyVo> pageReply(Long commentId, Long current) {
        Long userId = UserHolder.getUserId();
        long pageNo = current == null || current < 1 ? 1 : current;
        IPage<StrategyReplyVo> iPage = new Page<>(pageNo, SystemConstant.COMMENT_PAGE_SIZE);
        Page<StrategyReplyVo> page = baseMapper.pageReplies(commentId, iPage);
        Set<String> replyIds = template.opsForZSet().range(RedisConstant.LIKE_REPLY + userId, 0, -1);
        List<StrategyReplyVo> replyVOS = page.getRecords();
        if (CollUtil.isNotEmpty(replyVOS)) {
            replyVOS.forEach(replyVo ->
                    replyVo.setIsLike(replyIds != null && replyIds.contains(replyVo.getId().toString()))
            );
        }
        return new PageResult<>(page.getTotal(), replyVOS);
    }
}
