package com.dongd.crm.controller;

import com.dongd.common.constant.RedisConstant;
import com.dongd.common.pojo.dto.crm.LikeDto;
import com.dongd.common.util.CacheVersionUtil;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.common.validator.FlagValidator;
import com.dongd.common.pojo.dto.crm.MessageDto;
import com.dongd.crm.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Validated
@RestController
@Tag(name = "消息模块")
@RequiredArgsConstructor
@RequestMapping("/message")
public class MessageController {

    private final MessageService messageService;
    private final StringRedisTemplate template;
    private final CacheVersionUtil cacheVersionUtil;

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/getMyMessage")
    @Operation(summary = "查询我的消息")
    public Result<List<MessageDto>> getMyLike(
            @Parameter(description = "上次查询的最后一条消息的时间") @RequestParam(required = false) String lastTime) {
        return Result.success(messageService.rollPageLikeInfoVo(parseLastTime(lastTime)));
    }

    /**
     * 兼容毫秒时间戳与 ISO 日期时间字符串两种游标格式
     */
    private Long parseLastTime(String lastTime) {
        if (lastTime == null || lastTime.isBlank()) {
            return null;
        }
        String value = lastTime.trim();
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
        }
        try {
            return LocalDateTime.parse(value).toInstant(ZoneOffset.UTC).toEpochMilli();
        } catch (Exception e) {
            return null;
        }
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/like")
    @Operation(summary = "点赞")
    public Result<Void> like(@Validated @RequestBody LikeDto likeDto) {
        messageService.like(likeDto);
        return Result.success();
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/getMyReply")
    @Operation(summary = "查询我的回复")
    public Result<List<MessageDto>> getMyReply(
            @Parameter(description = "上次查询的最后一条回复的时间戳") Long lastTime) {
        return Result.success(messageService.rollPageReplyInfoVo(lastTime));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/confirm")
    @Operation(summary = "已读")
    public Result<Void> confirm(@RequestParam("type") @FlagValidator(value = {"1", "2", "3"}, message = "type参数错误") Integer type) {
        if (type == null) {
            return Result.error("type不能为空");
        }
        Long userId = UserHolder.getUserId();
        switch (type) {
            case 1 -> template.delete(RedisConstant.UNREAD_NOTICE + userId);
            case 2 -> template.delete(RedisConstant.UNREAD_COMMENT_REPLY + userId);
            // 回复 Tab 聚合了评论回复与商品讨论两类未读，type=3 时一并清除
            case 3 -> template.delete(List.of(
                    RedisConstant.UNREAD_COMMENT_REPLY + userId,
                    RedisConstant.UNREAD_DISCUSSION + userId));
        }
        cacheVersionUtil.bumpAfterCommit(RedisConstant.MEMBER_UNREAD_VERSION + UserHolder.getUserId());
        return Result.success();
    }
}
