package com.dongd.ai.agent.service.impl;

import com.dongd.ai.agent.service.AiCustomerServiceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * AI 客服 Agent 服务实现:RAG(RetrievalAugmentationAdvisor)+ 多轮记忆 + Tool Calling + 流式输出
 * </p>
 *
 * @author Ascence
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiCustomerServiceServiceImpl implements AiCustomerServiceService {

    private final ChatClient aiCustomerServiceChatClient;

    @Override
    public Flux<String> chat(String sessionId, String message, Long userId) {
        // 工具调用在 Reactor 流式线程中执行，无法读取请求线程的 UserHolder，
        // 通过 ToolContext 将 userId 传递到工具方法中
        Map<String, Object> toolContext = new HashMap<>();
        toolContext.put("userId", userId == null ? 0L : userId);

        // RAG 检索增强与多轮记忆均由 Advisor 完成:
        // - RetrievalAugmentationAdvisor:向量召回 + rerank 精排,注入知识上下文
        // - MessageChatMemoryAdvisor:按 sessionId 加载历史
        return aiCustomerServiceChatClient.prompt()
                .user(message)
                .toolContext(toolContext)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))
                .stream()
                .content();
    }
}
