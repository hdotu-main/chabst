package com.dongd.oms.controller;

import cn.hutool.core.util.StrUtil;
import com.dongd.common.pojo.dto.oms.PaymentCreateDto;
import com.dongd.common.util.Result;
import com.dongd.oms.pojo.vo.PaymentStatusVo;
import com.dongd.oms.pojo.vo.PaymentVo;
import com.dongd.oms.service.IPaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 支付控制器
 */
@Validated
@RestController
@Tag(name = "支付")
@RequiredArgsConstructor
@RequestMapping("/payment")
public class PaymentController {

    private final IPaymentService paymentService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/create")
    @Operation(summary = "创建支付单")
    public Result<PaymentVo> create(@RequestBody @Validated PaymentCreateDto dto, HttpServletRequest request) {
        return paymentService.createPayment(dto, resolveClientIp(request));
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/status/{orderId}")
    @Operation(summary = "查询支付状态")
    public Result<PaymentStatusVo> status(@PathVariable Long orderId,
                                          @RequestParam(required = false) Byte payType) {
        return paymentService.getPaymentStatus(orderId, payType);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (StrUtil.isNotBlank(ip) && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (StrUtil.isNotBlank(ip) && !"unknown".equalsIgnoreCase(ip)) {
            return ip;
        }
        return request.getRemoteAddr();
    }
}
