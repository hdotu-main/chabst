package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 用户已拥有的SKU信息
 * <p>
 * 查询用户购买过且已完成的商品SKU信息
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Data
@Schema(description = "用户已拥有的SKU信息")
public class UserOwnedSkuDto {

    @Schema(description = "SKU ID")
    private Long skuId;

    @Schema(description = "SKU编号")
    private String skuCode;

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "商品名称")
    private String productName;

    @Schema(description = "销售属性")
    private String specs;

    @Schema(description = "商品图片")
    private String cover;

    @Schema(description = "购买价格（分）")
    private Integer amount;

    @Schema(description = "购买数量")
    private Integer quantity;

    @Schema(description = "最新购买时间")
    private String purchaseTime;
}
