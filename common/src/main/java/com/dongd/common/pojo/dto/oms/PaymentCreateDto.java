package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建支付请求
 */
@Data
public class PaymentCreateDto {

    @NotNull(message = "订单ID不能为空")
    @Schema(description = "订单ID")
    private Long orderId;

    @NotNull(message = "支付方式不能为空")
    @Min(value = 1, message = "不支持的支付方式")
    @Max(value = 2, message = "不支持的支付方式")
    @Schema(description = "支付方式【1->支付宝 2->微信】")
    private Byte payType;

    @Schema(description = "支付终端【MOBILE->手机网站 PC->电脑网站】")
    private String scene;
}
