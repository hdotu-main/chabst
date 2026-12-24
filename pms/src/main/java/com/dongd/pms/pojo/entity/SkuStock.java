package com.dongd.pms.pojo.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 * 商品sku库存
 * </p>
 *
 * @author Ascence
 * @since 2025-12-30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("sku_stock")
@Schema(description="商品sku库存")
public class SkuStock implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "商品sku编码")
    private String skuCode;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "商品价格")
    private BigDecimal price;

    @Schema(description = "商品库存")
    private Integer stock;

    @Schema(description = "商品库存预警值")
    private Integer lowStock;

    @Schema(description = "商品锁定库存")
    private Integer lockStock;

    @Schema(description = "商品图片")
    private String picture;

    @Schema(description = "商品销量")
    private Integer saleCount;

    @Schema(description = "商品促销价格")
    private BigDecimal promotionPrice;

    @Schema(description = "商品销售属性")
    private String saleValue;


}

