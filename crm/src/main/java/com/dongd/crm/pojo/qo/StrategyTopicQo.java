package com.dongd.crm.pojo.qo;

import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StrategyTopicQo {

    @NotNull(message = "话题Id不能为空")
    @Schema(description = "话题Id")
    private Long topicId;

    @Schema(description = "上一次查询最后策略Id 首次传null")
    private Long lastStrategyId;

    @Schema(description = "上一次查询最后策略点赞数 首次传null")
    private Integer lastLikeCount;

    @NotNull(message = "排序不能为空")
    @FlagValidator(value = {"0", "1"}, message = "排序参数错误")
    @Schema(description = "排序 0-热门 1-最新")
    private Integer sort;
}
