package com.dongd.crm.pojo.qo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StrategyCommentQo {

    @NotNull(message = "攻略id不能为空")
    @Schema(description = "攻略id")
    private Long strategyId;

    @Schema(description = "上一次查询的最后一条评论的id")
    private Long lastCommentId;

    @Schema(description = "上一次查询的最后一条评论的点赞数")
    private Long lastLikeCount;

    @NotNull
    @Schema(description = "排序条件 0-点赞数 1-时间")
    private Byte order;
}
