package com.dongd.crm.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.crm.LikeDto;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.common.pojo.dto.pms.DiscussionDetailDto;
import com.dongd.common.pojo.enums.ActionTypeEnum;
import com.dongd.common.pojo.enums.LikeEnum;
import com.dongd.common.util.UserHolder;
import com.dongd.crm.feign.PmsFeignService;
import com.dongd.crm.mapper.StrategyCommentMapper;
import com.dongd.crm.mapper.StrategyReplyMapper;
import com.dongd.crm.pojo.entity.Member;
import com.dongd.crm.pojo.entity.Picture;
import com.dongd.crm.pojo.entity.Strategy;
import com.dongd.crm.pojo.entity.StrategyComment;
import com.dongd.crm.pojo.entity.StrategyReply;
import com.dongd.crm.service.IMemberService;
import com.dongd.crm.service.InteractionCacheService;
import com.dongd.crm.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

import static com.dongd.common.constant.SystemConstant.ROLL_PAGE_SIZE;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final InteractionCacheService interactionCacheService;
    private final StringRedisTemplate template;
    private final PmsFeignService pmsFeignService;
    private final IMemberService memberService;
    private final StrategyCommentMapper strategyCommentMapper;
    private final StrategyReplyMapper strategyReplyMapper;

    @Override
    public List<MessageDto> rollPageLikeInfoVo(Long lastTime) {
        Set<ZSetOperations.TypedTuple<String>> likeResults = getLikeResults(lastTime);
        if (CollUtil.isEmpty(likeResults)) return Collections.emptyList();
        return processLikeResults(likeResults);
    }

    private Set<ZSetOperations.TypedTuple<String>> getLikeResults(Long lastTime) {
        long offset;
        long lastScore;
        if (lastTime == null) {
            offset = 0;
            lastScore = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        } else {
            offset = 1;
            lastScore = lastTime;
        }
        return template.opsForZSet().reverseRangeByScoreWithScores(
                RedisConstant.LIKE + UserHolder.getUserId(),
                LocalDateTime.now().minusMonths(3).toInstant(ZoneOffset.UTC).toEpochMilli(),
                lastScore,
                offset,
                ROLL_PAGE_SIZE
        );
    }

    private List<MessageDto> processLikeResults(Set<ZSetOperations.TypedTuple<String>> likeResults) {
        List<LikeItem> items = new ArrayList<>();
        for (ZSetOperations.TypedTuple<String> result : likeResults) {
            if (result.getValue() == null || result.getScore() == null) {
                continue;
            }
            String[] split = result.getValue().split("/");
            if (split.length < 3) {
                continue;
            }
            LocalDateTime createTime = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(result.getScore().longValue()), ZoneOffset.UTC);
            items.add(new LikeItem(split[0], Long.parseLong(split[1]), Long.parseLong(split[2]), createTime));
        }
        if (items.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> likerIds = items.stream().map(LikeItem::likerId).distinct().toList();
        Map<Long, Member> memberMap = Db.lambdaQuery(Member.class)
                .in(Member::getId, likerIds)
                .list()
                .stream()
                .collect(Collectors.toMap(Member::getId, m -> m, (a, b) -> a));

        List<Long> strategyIds = items.stream().filter(i -> "1".equals(i.code())).map(LikeItem::targetId).distinct().toList();
        List<Long> commentIds = items.stream().filter(i -> "2".equals(i.code())).map(LikeItem::targetId).distinct().toList();
        List<Long> replyIds = items.stream().filter(i -> "3".equals(i.code())).map(LikeItem::targetId).distinct().toList();
        List<Long> discussionIds = items.stream().filter(i -> "4".equals(i.code())).map(LikeItem::targetId).distinct().toList();
        List<Long> discussionReplyIds = items.stream().filter(i -> "5".equals(i.code())).map(LikeItem::targetId).distinct().toList();

        Map<Long, StrategyReply> replyMap = new HashMap<>();
        if (CollUtil.isNotEmpty(replyIds)) {
            replyMap = Db.lambdaQuery(StrategyReply.class)
                    .in(StrategyReply::getId, replyIds)
                    .list()
                    .stream().collect(Collectors.toMap(StrategyReply::getId, v -> v, (a, b) -> a));
        }
        // 评论通知需要反查所属攻略；回复通知需要先通过回复找到评论再反查所属攻略
        List<Long> allCommentIds = new ArrayList<>(commentIds);
        replyMap.values().forEach(reply -> {
            if (reply.getCommentId() != null) {
                allCommentIds.add(reply.getCommentId());
            }
        });
        Map<Long, StrategyComment> commentMap = new HashMap<>();
        if (CollUtil.isNotEmpty(allCommentIds)) {
            commentMap = Db.lambdaQuery(StrategyComment.class)
                    .in(StrategyComment::getId, allCommentIds.stream().distinct().toList())
                    .list()
                    .stream().collect(Collectors.toMap(StrategyComment::getId, v -> v, (a, b) -> a));
        }
        Set<Long> allStrategyIds = new HashSet<>(strategyIds);
        commentMap.values().forEach(comment -> {
            if (comment.getStrategyId() != null) {
                allStrategyIds.add(comment.getStrategyId());
            }
        });
        Map<Long, Strategy> strategyMap = new HashMap<>();
        if (CollUtil.isNotEmpty(allStrategyIds)) {
            strategyMap = Db.lambdaQuery(Strategy.class)
                    .in(Strategy::getId, allStrategyIds)
                    .list()
                    .stream().collect(Collectors.toMap(Strategy::getId, v -> v, (a, b) -> a));
        }
        Map<Long, DiscussionDetailDto> discussionMap = new HashMap<>();
        if (CollUtil.isNotEmpty(discussionIds)) {
            List<DiscussionDetailDto> list = pmsFeignService.listByIds(discussionIds).getData();
            if (CollUtil.isNotEmpty(list)) {
                discussionMap = list.stream().collect(Collectors.toMap(DiscussionDetailDto::getId, v -> v, (a, b) -> a));
            }
        }
        Map<Long, DiscussionDetailDto> discussionReplyMap = new HashMap<>();
        if (CollUtil.isNotEmpty(discussionReplyIds)) {
            List<DiscussionDetailDto> list = pmsFeignService.listByIds(discussionReplyIds).getData();
            if (CollUtil.isNotEmpty(list)) {
                discussionReplyMap = list.stream().collect(Collectors.toMap(DiscussionDetailDto::getId, v -> v, (a, b) -> a));
            }
        }

        List<MessageDto> messageDTOS = new ArrayList<>();
        for (LikeItem item : items) {
            MessageDto messageDto = new MessageDto();
            messageDto.setCreateTime(item.createTime());
            messageDto.setMemberId(item.likerId());
            Member liker = memberMap.get(item.likerId());
            if (liker != null) {
                messageDto.setMemberName(liker.getNickname());
                messageDto.setMemberAvatar(liker.getAvatar());
            }
            switch (item.code()) {
                case "1" -> {
                    Strategy strategy = strategyMap.get(item.targetId());
                    if (strategy == null) continue;
                    messageDto.setType(ActionTypeEnum.LIKE_STRATEGY);
                    messageDto.setTarget(strategy.getTitle());
                    messageDto.setStrategyId(strategy.getId());
                    messageDto.setTitle(strategy.getTitle());
                }
                case "2" -> {
                    StrategyComment comment = commentMap.get(item.targetId());
                    if (comment == null) continue;
                    messageDto.setType(ActionTypeEnum.LIKE_COMMENT);
                    messageDto.setTarget(comment.getContent());
                    messageDto.setCommentId(comment.getId());
                    Strategy strategy = strategyMap.get(comment.getStrategyId());
                    if (strategy != null) {
                        messageDto.setStrategyId(strategy.getId());
                        messageDto.setTitle(strategy.getTitle());
                    }
                }
                case "3" -> {
                    StrategyReply reply = replyMap.get(item.targetId());
                    if (reply == null) continue;
                    messageDto.setType(ActionTypeEnum.LIKE_REPLY);
                    messageDto.setTarget(reply.getContent());
                    messageDto.setCommentId(reply.getCommentId());
                    messageDto.setReplyId(reply.getId());
                    StrategyComment comment = commentMap.get(reply.getCommentId());
                    if (comment != null) {
                        Strategy strategy = strategyMap.get(comment.getStrategyId());
                        if (strategy != null) {
                            messageDto.setStrategyId(strategy.getId());
                            messageDto.setTitle(strategy.getTitle());
                        }
                    }
                }
                case "4" -> {
                    DiscussionDetailDto discussion = discussionMap.get(item.targetId());
                    if (discussion == null) continue;
                    messageDto.setType(ActionTypeEnum.LIKE_DISCUSSION);
                    messageDto.setTarget(discussion.getContent());
                }
                case "5" -> {
                    DiscussionDetailDto discussion = discussionReplyMap.get(item.targetId());
                    if (discussion == null) continue;
                    messageDto.setType(ActionTypeEnum.LIKE_DISCUSSION);
                    messageDto.setTarget(discussion.getContent());
                }
                default -> {
                    continue;
                }
            }
            messageDTOS.add(messageDto);
        }
        fillStrategyCovers(messageDTOS);
        return messageDTOS;
    }

    private record LikeItem(String code, Long targetId, Long likerId, LocalDateTime createTime) {
    }

    @Override
    public void like(LikeDto likeDto) {
        Long id = likeDto.getId();
        Long memberId = UserHolder.getUserId();
        if (id == null || memberId == null) {
            return;
        }
        LikeEnum likeType = likeDto.getLikeType();
        if (likeType == null) {
            return;
        }
        int code = likeType.getCode();
        // 根据被点赞对象反查真实作者和分类，避免客户端伪造目标用户（元数据走 Redis 缓存）
        InteractionCacheService.LikeTarget target = interactionCacheService.resolveLikeTarget(
                code, id, likeDto.getTargetId(), likeDto.getCategoryId());
        // 不允许给自己点赞，避免刷高获赞数
        if (target == null || target.memberId() == null || target.memberId().equals(memberId)) {
            return;
        }
        // 点赞状态、计数增量、通知、兴趣权重在 Redis 中一次 Lua 原子完成，计数由定时任务异步落库
        interactionCacheService.toggleLike(memberId, code, id, target.memberId(), target.categoryId());
    }

    @Override
    public List<MessageDto> rollPageReplyInfoVo(Long lastTime) {
        long offset;
        long lastScore;
        if (lastTime == null) {
            offset = 0;
            lastScore = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
        } else {
            offset = 1;
            lastScore = lastTime;
        }

        Set<ZSetOperations.TypedTuple<String>> typedTuples = template.opsForZSet().reverseRangeByScoreWithScores(
                RedisConstant.REPLY + UserHolder.getUserId(),
                LocalDateTime.now().minusMonths(3).toInstant(ZoneOffset.UTC).toEpochMilli(),
                lastScore,
                offset,
                ROLL_PAGE_SIZE
        );

        if (typedTuples == null || typedTuples.isEmpty())
            return Collections.emptyList();

        List<Long> strategyCommentIds = new ArrayList<>();
        List<Long> discussionIds = new ArrayList<>();
        List<Long> discussionReplyIds = new ArrayList<>();
        List<Long> strategyReplyIds = new ArrayList<>();
        List<Long> productReplyIds = new ArrayList<>();

        typedTuples.forEach(typedTuple -> {
            if (typedTuple == null || typedTuple.getValue() == null) return;
            String[] split = typedTuple.getValue().split("/");
            switch (split[0]) {
                case "1" -> strategyCommentIds.add(Long.parseLong(split[1]));
                case "2" -> discussionIds.add(Long.parseLong(split[1]));
                case "3" -> discussionReplyIds.add(Long.parseLong(split[1]));
                case "4" -> strategyReplyIds.add(Long.parseLong(split[1]));
                case "5" -> productReplyIds.add(Long.parseLong(split[1]));
            }
        });

        List<MessageDto> commentMsg = new ArrayList<>();

        if (CollUtil.isNotEmpty(strategyCommentIds)) {
            List<MessageDto> list = strategyCommentMapper.listMessageByIds(strategyCommentIds);
            excessMessages(list);
            commentMsg.addAll(list.stream()
                    .peek(messageDto -> messageDto.setType(ActionTypeEnum.COMMENT_STRATEGY))
                    .collect(Collectors.toCollection(ArrayList::new)));
        }
        if (CollUtil.isNotEmpty(strategyReplyIds)) {
            List<MessageDto> list = strategyReplyMapper.listMessageByIds(strategyReplyIds);
            excessMessages(list);
            commentMsg.addAll(list.stream()
                    .peek(messageDto -> messageDto.setType(ActionTypeEnum.REPLY_COMMENT))
                    .collect(Collectors.toCollection(ArrayList::new)));
        }
        if (CollUtil.isNotEmpty(discussionIds)) {
            List<MessageDto> list = pmsFeignService.listMessageByIdsDiscussion(discussionIds).getData();
            excessMessages(list);
            commentMsg.addAll(list.stream()
                    .peek(messageDto -> messageDto.setType(ActionTypeEnum.COMMENT_DISCUSSION))
                    .collect(Collectors.toCollection(ArrayList::new)));
        }
        if (CollUtil.isNotEmpty(discussionReplyIds)) {
            List<MessageDto> list = pmsFeignService.listMessageByIdsReply(discussionReplyIds).getData();
            excessMessages(list);
            commentMsg.addAll(list.stream()
                    .peek(messageDto -> messageDto.setType(ActionTypeEnum.REPLY_COMMENT))
                    .collect(Collectors.toCollection(ArrayList::new)));
        }
        if (CollUtil.isNotEmpty(productReplyIds)) {
            List<MessageDto> list = pmsFeignService.listMessageByIds(productReplyIds).getData();
            excessMessages(list);
            commentMsg.addAll(list.stream()
                    .peek(messageDto -> messageDto.setType(ActionTypeEnum.REPLY_COMMENT))
                    .collect(Collectors.toCollection(ArrayList::new)));
        }

        commentMsg.sort(Comparator.comparing(MessageDto::getCreateTime));
        Collections.reverse(commentMsg);
        fillStrategyCovers(commentMsg);

        return commentMsg;
    }

    /**
     * 为消息中的攻略补充封面（取 pic_sequence 中的第一张图片）
     */
    private void fillStrategyCovers(List<MessageDto> messages) {
        if (CollUtil.isEmpty(messages)) {
            return;
        }
        List<Long> strategyIds = messages.stream()
                .map(MessageDto::getStrategyId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(strategyIds)) {
            return;
        }
        Map<Long, String> picSequenceMap = Db.lambdaQuery(Strategy.class)
                .in(Strategy::getId, strategyIds)
                .list()
                .stream()
                .collect(Collectors.toMap(Strategy::getId, s -> s.getPicSequence() == null ? "" : s.getPicSequence(), (a, b) -> a));
        Map<Long, Long> firstPicIdMap = new HashMap<>();
        picSequenceMap.forEach((strategyId, picSequence) -> {
            Long picId = parseFirstPictureId(picSequence);
            if (picId != null) {
                firstPicIdMap.put(strategyId, picId);
            }
        });
        if (firstPicIdMap.isEmpty()) {
            return;
        }
        Map<Long, String> pictureUrlMap = Db.lambdaQuery(Picture.class)
                .in(Picture::getId, firstPicIdMap.values().stream().distinct().toList())
                .list()
                .stream()
                .collect(Collectors.toMap(Picture::getId, Picture::getUrl, (a, b) -> a));
        messages.forEach(message -> {
            Long picId = firstPicIdMap.get(message.getStrategyId());
            if (picId != null) {
                message.setCover(pictureUrlMap.get(picId));
            }
        });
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

    private void excessMessages(List<MessageDto> messages) {
        if (CollUtil.isEmpty(messages))
            return;
        List<Long> memberIds = messages.stream().map(MessageDto::getMemberId).distinct().toList();
        Map<Long, Member> memberMap = memberService.listByIds(memberIds)
                .stream()
                .collect(Collectors.toMap(Member::getId, m -> m, (a, b) -> a));
        for (MessageDto message : messages) {
            Member member = memberMap.get(message.getMemberId());
            if (member != null) {
                message.setMemberName(member.getNickname());
                message.setMemberAvatar(member.getAvatar());
            }
        }
    }
}
