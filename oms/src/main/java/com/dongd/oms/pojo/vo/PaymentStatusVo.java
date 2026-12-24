package com.dongd.oms.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付状态
 */
@Data
public class PaymentStatusVo {

    @Schema(description = "订单ID")
    private Long orderId;

    @Schema(description = "订单编号")
    private String orderSn;

    @Schema(description = "订单状态【0->待付款 1->待发货 2->已发货 3->已完成 4->已关闭 5->无效订单】")
    private Byte status;

    @Schema(description = "是否已支付")
    private Boolean paid;

    @Schema(description = "支付方式【0->未支付 1->支付宝 2->微信】")
    private Byte payType;

    @Schema(description = "支付金额")
    private BigDecimal payAmount;

    @Schema(description = "支付时间")
    private LocalDateTime payTime;

    @Schema(description = "渠道交易状态")
    private String tradeStatus;
}
