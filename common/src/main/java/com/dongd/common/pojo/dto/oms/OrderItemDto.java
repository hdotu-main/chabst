package com.dongd.common.pojo.dto.oms;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItemDto {

    @NotNull(message = "订单项id不能为空")
    @Schema(description = "主键id")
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
    private String productPicture;
}
