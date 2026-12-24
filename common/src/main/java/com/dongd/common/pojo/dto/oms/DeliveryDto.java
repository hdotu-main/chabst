package com.dongd.common.pojo.dto.oms;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeliveryDto {

    @Schema(title = "订单id")
    @NotNull(message = "订单id不能为空")
    private Long orderId;

    @Schema(title = "物流公司")
    @NotBlank(message = "物流公司不能为空")
    @Size(max = 64, message = "物流公司名称过长")
    private String deliveryCompany;

    @Schema(title = "物流单号")
    @NotBlank(message = "物流单号不能为空")
    @Size(max = 64, message = "物流单号过长")
    @Pattern(regexp = "^[A-Za-z0-9-]{4,40}$", message = "物流单号格式不正确")
    private String deliverySn;
}
