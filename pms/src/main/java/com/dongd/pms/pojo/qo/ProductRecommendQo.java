package com.dongd.pms.pojo.qo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 商品推荐查询参数
 */
@Data
public class ProductRecommendQo {

    @Schema(description = "当前页码")
    @Min(value = 1, message = "当前页码不能小于1")
    private Long current = 1L;

    @Schema(description = "每页数量")
    @Min(value = 1, message = "每页数量不能小于1")
    private Long size = 20L;

    @Schema(description = "商品分类id")
    private Long categoryId;

    @Schema(description = "商品品牌id")
    private Long brandId;

    @Schema(description = "刷新随机种子：同一次刷新翻页时保持不变，下拉刷新时重新生成")
    private Long seed;
}
