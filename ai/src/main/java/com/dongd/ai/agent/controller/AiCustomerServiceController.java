package com.dongd.ai.agent.controller;

import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.ai.agent.pojo.ChatRequest;
import com.dongd.ai.agent.service.AiCustomerServiceService;
import com.dongd.ai.agent.service.KnowledgeBaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * <p>
 * AI 客服 Agent 控制器(SSE 流式)
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/ai-customer-service")
@Tag(name = "AI 客服")
@RequiredArgsConstructor
public class AiCustomerServiceController {

    private final AiCustomerServiceService aiCustomerServiceService;
    private final KnowledgeBaseService knowledgeBaseService;

    /**
     * AI 客服对话(SSE 流式返回)
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "AI客服对话")
    public SseEmitter chat(@RequestBody @Valid ChatRequest request) {
        SseEmitter emitter = new SseEmitter(0L);

        String rawSessionId = (request.getSessionId() == null || request.getSessionId().isBlank())
                ? "default" : request.getSessionId();
        // 会话ID拼接当前用户ID，避免不同用户会话串扰
        String sessionId = UserHolder.getUserId() + ":" + rawSessionId;

        // 工具调用在流式响应线程中执行，ThreadLocal 中的用户信息会丢失，
        // 因此在此处（请求线程）取出 userId 显式传入
        Long userId = UserHolder.getUserId();
        aiCustomerServiceService.chat(sessionId, request.getMessage(), userId)
                .doOnNext(token -> send(emitter, token))
                .doOnError(emitter::completeWithError)
                .doOnComplete(emitter::complete)
                .subscribe();

        return emitter;
    }

    /**
     * 同步客服知识库(管理员手动触发)
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/knowledge/sync")
    @Operation(summary = "同步客服知识库")
    public Result<Void> syncKnowledge() {
        knowledgeBaseService.sync();
        return Result.success();
    }

    private void send(SseEmitter emitter, String token) {
        try {
            emitter.send(SseEmitter.event().data(token));
        } catch (IOException e) {
            log.warn("SSE发送失败,客户端可能已断开: {}", e.getMessage());
            emitter.completeWithError(e);
        }
    }
}
