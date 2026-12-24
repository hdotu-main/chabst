package com.dongd.crm.controller;


import com.dongd.common.pojo.dto.crm.ChatDto;
import com.dongd.common.util.Result;
import com.dongd.crm.pojo.vo.ChatVo;
import com.dongd.crm.service.IChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 私聊内容表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "私聊内容表")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/chat")
public class ChatController {

    private final IChatService chatService;

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/rollPageHistory")
    @Operation(summary = "滚动分页查询对话记录")
    public Result<List<ChatVo>> rollPageHistory(
            @Parameter(description = "聊天对象用户id") Long targetId,
            @Parameter(description = "上次查询的最后一条消息id") Long lastId) {
        return Result.success(chatService.rollPageHistory(targetId, lastId));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/send")
    @Operation(summary = "发送消息")
    public Result<Void> send(@RequestBody @NotNull(message = "chatDto不能为空") ChatDto chatDto) {
        chatService.send(chatDto);
        return Result.success();
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/confirm")
    @Operation(summary = "已读消息")
    public Result<Void> confirm(@Parameter(description = "聊天对象用户id") Long targetId) {
        chatService.confirm(targetId);
        return Result.success();
    }

    @PreAuthorize("hasRole('USER')")
    @PutMapping("/withdraw")
    @Operation(summary = "撤回消息")
    public Result<Void> withdraw(
            @Parameter(description = "聊天对象用户id") Long targetId,
            @Parameter(description = "倒数第几条消息") Integer number) {
        return chatService.withdraw(targetId, number);
    }
}
