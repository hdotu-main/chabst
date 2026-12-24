package com.dongd.ai.agent.controller;

import com.dongd.ai.agent.pojo.ChatRequest;
import com.dongd.ai.agent.service.AiAgentService;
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
 * 云端托管 Agent 接口(百炼 DashScope Agent 应用,SSE 流式)
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/ai-agent")
@Tag(name = "云端 Agent")
@RequiredArgsConstructor
public class AiAgentController {

    private final AiAgentService aiAgentService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "云端Agent对话")
    public SseEmitter chat(@RequestBody @Valid ChatRequest request) {
        SseEmitter emitter = new SseEmitter(0L);

        aiAgentService.chat(request.getMessage())
                .doOnNext(token -> send(emitter, token))
                .doOnError(emitter::completeWithError)
                .doOnComplete(emitter::complete)
                .subscribe();

        return emitter;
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
