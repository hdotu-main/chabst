package com.dongd.ai.agent.pojo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p>
 * AI 客服对话请求
 * </p>
 *
 * @author Ascence
 */
@Data
public class ChatRequest {

    @Schema(description = "会话ID,用于多轮记忆隔离")
    private String sessionId;

    @Schema(description = "用户消息")
    @NotBlank(message = "消息不能为空")
    private String message;
}
