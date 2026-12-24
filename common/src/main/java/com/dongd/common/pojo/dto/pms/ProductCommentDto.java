package com.dongd.common.pojo.dto.pms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProductCommentDto {

    @Schema(description = "商品id")
    @NotNull(message = "商品id不能为空")
    private Long productId;

    @Schema(description = "商品规格值")
    private String skuValue;

    @NotNull(message = "商品评分不能为空")
    @Schema(description = "商品评分 1-5")
    private Integer star;

    @NotEmpty(message = "商品评价内容不能为空")
    @Schema(description = "商品评价内容")
    private String content;

    @Schema(description = "订单id")
    @NotNull(message = "订单id不能为空")
    private Long orderId;
}
