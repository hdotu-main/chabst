package com.dongd.ai.agent.service.impl;

import com.alibaba.cloud.ai.dashscope.agent.DashScopeAgent;
import com.dongd.ai.agent.service.AiAgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

/**
 * <p>
 * 云端托管 Agent 实现:调用百炼 DashScope Agent 应用(在控制台可视化编排工具/RAG/提示词),
 * 通过 appId 定位应用,流式返回结果。
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAgentServiceImpl implements AiAgentService {

    private final DashScopeAgent dashScopeAgent;

    @Override
    public Flux<String> chat(String message) {
        return dashScopeAgent.stream(new Prompt(message))
                .map(AiAgentServiceImpl::extractText)
                .filter(StringUtils::hasText)
                .doOnError(e -> log.error("云端 Agent 调用失败: {}", e.getMessage()));
    }

    private static String extractText(ChatResponse response) {
        if (response == null || response.getResult() == null) {
            return "";
        }
        AssistantMessage output = response.getResult().getOutput();
        return output == null ? "" : output.getText();
    }
}
