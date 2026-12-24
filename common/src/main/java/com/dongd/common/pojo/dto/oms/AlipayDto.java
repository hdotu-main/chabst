package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AlipayDto {

    @NotEmpty(message = "商户订单号不能为空")
    @Schema(description = "商户订单号，商家自定义，保持唯一性")
    private String outTradeNo;

    @NotEmpty(message = "商品标题不能为空")
    @Schema(description = "商品的标题/交易标题/订单标题/订单关键字等")
    private String subject;

    @NotEmpty(message = "订单总金额不能为空")
    @Schema(description = "订单总金额，单位为元，精确到小数点后两位")
    private BigDecimal totalAmount;
}
