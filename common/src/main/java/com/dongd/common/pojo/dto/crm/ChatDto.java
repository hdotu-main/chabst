package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChatDto {

    @NotNull
    @Schema(description = "目标用户id")
    private Long targetId;

    @NotNull
    @Schema(description = "消息内容")
    private String content;
}
