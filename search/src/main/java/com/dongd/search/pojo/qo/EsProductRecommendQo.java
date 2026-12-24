package com.dongd.search.pojo.qo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EsProductRecommendQo {

    @Schema(description = "商品ID")
    @NotNull(message = "商品ID不能为空")
    @Min(value = 1, message = "商品ID不能小于1")
    private Long id;

    @Schema(description = "当前页码")
    @NotNull(message = "当前页码不能为空")
    @Min(value = 1, message = "当前页码不能小于1")
    private Integer current;
}
