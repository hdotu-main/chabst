package com.dongd.common.pojo.dto.oms;

import com.dongd.common.valid.Insert;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderDto {

    @Schema(description = "收货地址ID")
    @NotNull(message = "收货地址ID不能为空", groups = Insert.class)
    private Long userAddressId;

    @Schema(description = "优惠券ID")
    private Long couponId;

    @Schema(description = "使用的积分数")
    private BigDecimal useIntegration;

    @Schema(description = "被选中的购物车商品ID")
    private List<Long> cartIds;

    @Schema(description = "商品id")
    private Long skuId;

    @Schema(description = "商品规格")
    private String specs;

    @Schema(description = "商品数量")
    private Integer quantity;

    @Schema(description = "秒杀活动ID")
    private Long flashPromotionId;

    @Schema(description = "秒杀场次ID")
    private Long flashPromotionSessionId;

    @Schema(description = "下单幂等键，用于防止重复提交订单")
    private String idempotencyKey;
}
