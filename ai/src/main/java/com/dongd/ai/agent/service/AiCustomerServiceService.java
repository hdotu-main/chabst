package com.dongd.ai.agent.service;

import reactor.core.publisher.Flux;

/**
 * <p>
 * AI 客服 Agent 服务
 * </p>
 *
 * @author Ascence
 */
public interface AiCustomerServiceService {

    /**
     * 流式对话
     *
     * @param sessionId 会话ID
     * @param message   用户消息
     * @param userId    当前登录用户ID(用于工具调用时查询该用户的数据)
     * @return 逐 token 的流式响应
     */
    Flux<String> chat(String sessionId, String message, Long userId);
}
