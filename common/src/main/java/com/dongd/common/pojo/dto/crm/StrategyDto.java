package com.dongd.common.pojo.dto.crm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StrategyDto {

    @Schema(description = "主键id")
    @NotNull(message = "id不能为空")
    private Long id;

    @Schema(description = "分类id")
    private Long categoryId;

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "话题id")
    private Long topicId;

    @Schema(description = "话题名称")
    private String topicName;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "内容")
    private String content;

    @Schema(description = "图片顺序 图片id用,连接")
    private String picSequence;
}
