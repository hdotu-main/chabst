package com.dongd.oms.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 订单内所含商品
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
@TableName("order_item")
@Schema(description="订单内所含商品")
public class    OrderItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键id")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "订单id")
    private Long orderId;

    @Schema(description = "订单编号")
    private String orderSn;

    @Schema(description = "商品sku_id")
    private Long skuId;

    @Schema(description = "商品sku编号")
    private String skuCode;

    @Schema(description = "商品id")
    private Long productId;

    @Schema(description = "商品编号")
    private String productSn;

    @Schema(description = "商品名称")
    private String productName;

    @Schema(description = "商品销售属性")
    private String specs;

    @Schema(description = "商品价格")
    private BigDecimal amount;

    @Schema(description = "商品数量")
    private Integer quantity;

    @Schema(description = "商品图片")
    private String cover;
}
