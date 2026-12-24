package com.dongd.oms.controller;

import cn.hutool.core.util.StrUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.util.Result;
import com.dongd.oms.service.WeChatPayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * 微信支付控制器
 *
 * @author Ascence
 * @since 2026-02-01
 */
@Validated
@RestController
@Tag(name = "微信支付")
@RequiredArgsConstructor
@RequestMapping("/wechatpay")
public class WeChatPayController {

    private final WeChatPayService weChatPayService;

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/nativePay")
    @Operation(summary = "微信扫码支付")
    public Result<String> nativePay(@RequestParam @NotNull(message = "订单号不能为空") String orderSn,
                                    @RequestParam @NotNull(message = "支付金额不能为空") BigDecimal amount,
                                    @RequestParam @NotNull(message = "商品描述不能为空") String description) {
        return Result.success(weChatPayService.nativePay(orderSn, amount, description));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/jsapiPay")
    @Operation(summary = "微信JSAPI支付（小程序、公众号）")
    public Result<String> jsapiPay(@RequestParam @NotNull(message = "订单号不能为空") String orderSn,
                                   @RequestParam @NotNull(message = "支付金额不能为空") BigDecimal amount,
                                   @RequestParam @NotNull(message = "商品描述不能为空") String description,
                                   @RequestParam @NotNull(message = "用户openid不能为空") String openid) {
        return Result.success(weChatPayService.jsapiPay(orderSn, amount, description, openid));
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/h5Pay")
    @Operation(summary = "微信H5支付")
    public Result<String> h5Pay(@RequestParam @NotNull(message = "订单号不能为空") String orderSn,
                                @RequestParam @NotNull(message = "支付金额不能为空") BigDecimal amount,
                                @RequestParam @NotNull(message = "商品描述不能为空") String description,
                                HttpServletRequest request) {
        return Result.success(weChatPayService.h5Pay(orderSn, amount, description, resolveClientIp(request)));
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/query")
    @Operation(summary = "查询微信支付订单状态")
    public Result<String> query(@RequestParam @NotNull(message = "订单号不能为空") String orderSn) {
        return Result.success(weChatPayService.queryOrder(orderSn));
    }

    @PublicAccess
    @PostMapping("/notify")
    @Operation(summary = "微信支付异步回调")
    public String notify(@RequestBody String body) {
        return weChatPayService.notify(body);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/refund")
    @Operation(summary = "微信退款")
    public Result<String> refund(@RequestParam @NotNull(message = "订单号不能为空") String orderSn,
                                 @RequestParam(required = false) String transactionId,
                                 @RequestParam @NotNull(message = "退款金额不能为空") BigDecimal refundAmount,
                                 @RequestParam @NotNull(message = "退款原因不能为空") String refundReason) {
        return Result.success(weChatPayService.refund(orderSn, transactionId, refundAmount, refundReason));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/queryRefund")
    @Operation(summary = "查询微信退款状态")
    public Result<String> queryRefund(@RequestParam @NotNull(message = "退款单号不能为空") String outRefundNo) {
        return Result.success(weChatPayService.queryRefund(outRefundNo));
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
