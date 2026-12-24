package com.dongd.search.pojo.qo;

import com.dongd.common.validator.FlagValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EsProductIntegrativeQo {

    @Schema(description = "商品名, 商品副标题, 品牌名, 商品种类名")
    @Size(min = 1, message = "关键字不能为空字符")
    private String keyword;

    @Schema(description = "品牌ID")
    @Min(value = 1, message = "品牌ID不能小于1")
    private Long brandId;

    @Schema(description = "商品种类ID")
    @Min(value = 1, message = "商品种类ID不能小于1")
    private Long categoryId;

    @Schema(description = "当前页码")
    @Min(value = 1, message = "当前页码不能为空")
    @NotNull(message = "当前页码不能为空")
    private Integer current;

    @Schema(description = "排序字段 0-按相关度 1-按新品 2-按销量 3-价格从低到高 4-价格从高到低")
    @NotNull(message = "排序字段不能为空")
    @FlagValidator(value = {"0", "1", "2", "3", "4"}, message = "排序字段不能为空")
    private Byte sort;
}
