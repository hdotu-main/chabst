package com.dongd.oms.pojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 创建支付结果
 */
@Data
public class PaymentVo {

    @Schema(description = "订单ID")
    private Long orderId;

    @Schema(description = "订单编号")
    private String orderSn;

    @Schema(description = "支付方式【1->支付宝 2->微信】")
    private Byte payType;

    @Schema(description = "支付金额")
    private BigDecimal payAmount;

    @Schema(description = "支付宝支付表单HTML（前端解析后提交到支付宝网关）")
    private String payForm;

    @Schema(description = "微信H5支付跳转链接")
    private String payUrl;
}
