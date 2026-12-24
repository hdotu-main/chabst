package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StrategyReplyDto {

    @NotNull(message = "攻略ID不能为空")
    @Schema(description = "攻略ID")
    private Long strategyId;

    @NotNull(message = "攻略评论ID不能为空")
    @Schema(description = "攻略评论ID")
    private Long strategyCommentId;

    @Schema(description = "内容")
    @NotEmpty(message = "内容不能为空")
    private String content;

    @NotNull(message = "当前评论作者ID不能为空")
    @Schema(description = "当前评论作者ID")
    private Long targetId;

    @Schema(description = "是否回复的为评论")
    private Boolean isToComment;
}
