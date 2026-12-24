package com.dongd.ai.agent.service;

import reactor.core.publisher.Flux;

/**
 * <p>
 * 云端托管 Agent 服务(基于百炼 DashScope Agent 应用)
 * </p>
 *
 * @author Ascence
 */
public interface AiAgentService {

    /**
     * 调用云端托管 Agent(流式返回)
     *
     * @param message 用户消息
     * @return 逐 token 的文本流
     */
    Flux<String> chat(String message);
}
