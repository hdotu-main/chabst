package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StrategyCommentDto {

    @NotNull(message = "攻略ID不能为空")
    @Schema(description = "攻略ID")
    private Long strategyId;

    @Schema(description = "内容")
    @NotEmpty(message = "内容不能为空")
    private String content;

    @NotNull(message = "当前攻略作者ID不能为空")
    @Schema(description = "当前攻略作者ID")
    private Long targetId;
}
