package com.dongd.pms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.crm.MemberDto;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.DiscussionDto;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.pms.feign.CrmFeignService;
import com.dongd.pms.feign.OmsFeignService;
import com.dongd.pms.mapper.DiscussionMapper;
import com.dongd.pms.pojo.entity.Discussion;
import com.dongd.pms.pojo.vo.DiscussionVo;
import com.dongd.pms.service.IDiscussionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 商品讨论 服务实现类
 * </p>
 *
 * @author Ascence
 * @since 2026-01-21
 */
@Service
@RequiredArgsConstructor
public class DiscussionServiceImpl extends ServiceImpl<DiscussionMapper, Discussion> implements IDiscussionService {

    private final CrmFeignService crmFeignService;
    private final StringRedisTemplate template;
    private final OmsFeignService omsFeignService;

    @Override
    public List<DiscussionVo> pageItem(Long current, Long productId) {
        if (productId == null) {
            return List.of();
        }
        long pageNo = current == null || current < 1 ? 1 : current;
        List<Discussion> discussionList = lambdaQuery()
                .eq(Discussion::getProductId, productId)
                .orderByDesc(Discussion::getCreateTime)
                .eq(Discussion::getLevel, 0)
                .page(new Page<>(pageNo, 10))
                .getRecords();

        return getDiscussionVOList(discussionList);
    }

    private List<DiscussionVo> getDiscussionVOList(List<Discussion> discussionList) {
        List<DiscussionVo> discussionVOList = BeanUtil.copyToList(discussionList, DiscussionVo.class);

        Long userId = UserHolder.getUserId();
        Set<String> discussionIds = userId == null ? null
                : template.opsForZSet().range(RedisConstant.LIKE_DISCUSSION + userId, 0, -1);
        if (CollUtil.isNotEmpty(discussionVOList)) {
            discussionVOList.forEach(discussionVo ->
                    discussionVo.setLikeStatus(discussionIds != null && discussionIds.contains(discussionVo.getId().toString()))
            );
        }
        return discussionVOList;
    }

    @Override
    public List<DiscussionVo> pageReply(Long current, Long ownerId) {
        if (ownerId == null) {
            return List.of();
        }
        long pageNo = current == null || current < 1 ? 1 : current;
        List<Discussion> discussionList = lambdaQuery()
                .eq(Discussion::getOwnerId, ownerId)
                .orderByDesc(Discussion::getCreateTime)
                .eq(Discussion::getLevel, 1)
                .page(new Page<>(pageNo, 10))
                .getRecords();

        return getDiscussionVOList(discussionList);
    }

    @Override
    public Result<Void> removeItem(Long id) {
        Discussion discussion = getById(id);
        if (discussion == null) {
            return Result.error("讨论不存在");
        }
        Long currentUserId = UserHolder.getUserId();
        boolean isAdmin = "admin".equals(UserHolder.getUserType());
        if (!isAdmin && !discussion.getMemberId().equals(currentUserId)) {
            return Result.error("无权删除该讨论");
        }
        removeById(id);
        if (Integer.valueOf(0).equals(discussion.getLevel())) {
            // 删除题主讨论下的所有回复（回复的 owner_id 指向题主讨论 id）
            lambdaUpdate()
                    .eq(Discussion::getOwnerId, discussion.getId())
                    .remove();
            Long productId = discussion.getProductId();
            List<Long> ids = omsFeignService.getMemberIds(productId).getData();
            if (CollUtil.isNotEmpty(ids)) {
                for (Long targetId : ids) {
                    template.opsForZSet().remove(
                            RedisConstant.REPLY + targetId,
                            "2/" + discussion.getId()
                    );
                }
            }
        } else {
            Discussion parent = getById(discussion.getOwnerId());
            if (parent != null) {
                lambdaUpdate()
                        .eq(Discussion::getId, parent.getId())
                        .setSql("reply_count = GREATEST(reply_count - 1, 0)")
                        .update();
                template.opsForZSet().remove(
                        RedisConstant.REPLY + parent.getMemberId(),
                        "3/" + discussion.getId()
                );
            }
        }
        return Result.success();
    }

    @Override
    public Result<Void> add(DiscussionDto discussionDto) {
        if (discussionDto.getProductId() == null || StrUtil.isBlank(discussionDto.getContent())) {
            return Result.error("商品id和讨论内容不能为空");
        }
        MemberDto memberDto = crmFeignService.getById(UserHolder.getUserId()).getData();
        if (memberDto == null) {
            return Result.error("用户不存在");
        }
        Discussion discussion = BeanUtil.copyProperties(discussionDto, Discussion.class);
        discussion.setId(null);
        discussion.setMemberId(UserHolder.getUserId());
        discussion.setMemberName(memberDto.getNickname());
        discussion.setMemberAvatar(memberDto.getAvatar());
        discussion.setReplyCount(0);
        boolean isReply = discussionDto.getOwnerId() != null && discussionDto.getOwnerId() != 0;
        if (!isReply) {
            discussion.setOwnerId(null);
            discussion.setLevel(0);
            save(discussion);
            List<Long> ids = omsFeignService.getMemberIds(discussion.getProductId()).getData();
            if (CollUtil.isEmpty(ids)) {
                return Result.success();
            }
            template.executePipelined((RedisCallback<?>) connection -> {
                long now = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
                for (Long id : ids) {
                    connection.incr((RedisConstant.UNREAD_DISCUSSION + id).getBytes());
                    connection.incr((RedisConstant.MEMBER_UNREAD_VERSION + id).getBytes());
                    connection.zAdd(
                            (RedisConstant.REPLY + id).getBytes(),
                            now,
                            ("2/" + discussion.getId()).getBytes()
                    );
                }
                return null;
            });
        } else {
            Discussion targetDiscussion = getById(discussionDto.getOwnerId());
            if (targetDiscussion == null) {
                return Result.error("回复的讨论不存在");
            }
            if (!Integer.valueOf(0).equals(targetDiscussion.getLevel())) {
                return Result.error("只能回复主题讨论");
            }
            if (!targetDiscussion.getProductId().equals(discussionDto.getProductId())) {
                return Result.error("讨论不属于该商品");
            }
            discussion.setOwnerId(targetDiscussion.getId());
            discussion.setLevel(1);
            save(discussion);
            lambdaUpdate()
                    .eq(Discussion::getId, targetDiscussion.getId())
                    .setIncrBy(Discussion::getReplyCount, 1)
                    .update();
            template.opsForZSet().add(
                    RedisConstant.REPLY + targetDiscussion.getMemberId(),
                    "3/" + discussion.getId(),
                    LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()
            );
            template.opsForValue().increment(RedisConstant.UNREAD_DISCUSSION + targetDiscussion.getMemberId());
            template.opsForValue().increment(RedisConstant.MEMBER_UNREAD_VERSION + targetDiscussion.getMemberId());
        }

        return Result.success();
    }

    @Override
    public List<MessageDto> listMessageByIdsDiscussion(List<Long> ids) {
        return baseMapper.listMessageByIdsDiscussion(ids);
    }

    @Override
    public List<MessageDto> listMessageByIdsReply(List<Long> ids) {
        return baseMapper.listMessageByIdsReply(ids);
    }
}
