package com.dongd.crm.controller;


import com.dongd.common.util.Result;
import com.dongd.crm.pojo.vo.DialogueVo;
import com.dongd.crm.service.IDialogueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p>
 * 私聊表 前端控制器
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Tag(name = "私聊表")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/dialogue")
public class DialogueController {

    private final IDialogueService dialogueService;

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/rollPageDialogue")
    @Operation(summary = "滚动分页查询对话")
    public Result<List<DialogueVo>> rollPageDialogue(
            @Parameter(description = "上一次查询的最后一条对话id") Long lastDialogueId) {
        return Result.success(dialogueService.rollPageDialogue(lastDialogueId));
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/getDialogue")
    @Operation(summary = "按聊天对象用户id查询单个会话")
    public Result<DialogueVo> getDialogue(@Parameter(description = "聊天对象用户id") Long targetId) {
        return Result.success(dialogueService.getDialogue(targetId));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/addDialogue")
    @Operation(summary = "新建对话")
    public Result<DialogueVo> addDialogue(@Parameter(description = "聊天对象用户id") Long targetId) {
        dialogueService.addDialogue(targetId);
        return Result.success();
    }
}
