package com.dongd.common.pojo.dto.pms;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * SKU 与商品基础信息合并 DTO
 * <p>
 * 用于下单等场景，一次远程调用 / 一次联表查询即可获取价格、库存、促销、运费等所需字段
 * </p>
 */
@Data
public class SkuProductDto {

    @Schema(description = "sku主键id")
    private Long skuId;

    @Schema(description = "商品sku编码")
    private String skuCode;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "sku价格")
    private BigDecimal price;

    @Schema(description = "sku库存")
    private Integer stock;

    @Schema(description = "sku图片")
    private String picture;

    @Schema(description = "sku促销价格")
    private BigDecimal promotionPrice;

    @Schema(description = "商品编号")
    private String productSn;

    @Schema(description = "商品名称")
    private String productName;

    @Schema(description = "商品封面")
    private String cover;

    @Schema(description = "运费模版id")
    private Long freightId;

    @Schema(description = "商品重量")
    private BigDecimal weight;

    @Schema(description = "商品促销类型：0-无促销，1-促销，2-阶梯，3-满减 4-限时")
    private Byte promotionType;
}
