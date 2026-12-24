package com.dongd.oms.controller;

import cn.hutool.core.util.StrUtil;
import com.dongd.common.pojo.annotation.PublicAccess;
import com.dongd.common.util.Result;
import com.dongd.common.util.UserHolder;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.properties.AlipayProperties;
import com.dongd.oms.service.AlipayService;
import com.dongd.oms.service.IOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Validated
@RestController
@Tag(name = "支付宝")
@RequiredArgsConstructor
@RequestMapping("/alipay")
public class AlipayController {

    private final AlipayService alipayService;
    private final AlipayProperties alipayProperties;
    private final IOrderService orderService;

    @PublicAccess
    @PostMapping(value = "/notify", produces = "text/plain;charset=UTF-8")
    @Operation(summary = "支付宝异步回调")
    public String notify(HttpServletRequest request) {
        Map<String, String> params = extractParams(request);
        return alipayService.notify(params);
    }

    @PublicAccess
    @GetMapping("/return")
    @Operation(summary = "支付宝支付同步跳转")
    public void returnPage(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, String> params = extractParams(request);
        String orderSn = alipayService.handleReturn(params);
        Order order = null;
        boolean paid = false;
        if (StrUtil.isNotBlank(orderSn)) {
            order = orderService.lambdaQuery().eq(Order::getOrderSn, orderSn).one();
            paid = order != null && order.getStatus() != null && order.getStatus() != 0 && order.getStatus() != 4;
        }
        String frontendUrl = StrUtil.isNotBlank(alipayProperties.getFrontendUrl())
                ? alipayProperties.getFrontendUrl()
                : "http://localhost:5173";
        frontendUrl = StrUtil.removeSuffix(frontendUrl, "/");
        String target;
        if (order != null) {
            target = frontendUrl + "/order/detail/" + order.getId() + "?payResult=" + (paid ? "success" : "pending");
        } else {
            target = frontendUrl + "/order/list?payResult=pending";
        }
        response.sendRedirect(target);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/query")
    @Operation(summary = "支付宝交易查询")
    public Result<String> query(String outTradeNo, String tradeNo) {
        if (StrUtil.isNotBlank(outTradeNo)) {
            Order order = orderService.lambdaQuery().eq(Order::getOrderSn, outTradeNo).one();
            if (order == null) {
                return Result.error("订单不存在");
            }
            if (!order.getMemberId().equals(UserHolder.getUserId())) {
                return Result.error("无权查询该订单");
            }
        }
        return Result.success(alipayService.query(outTradeNo, tradeNo));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/refund")
    @Operation(summary = "支付宝退款")
    public Result<String> refund(@RequestParam String orderSn,
                                 @RequestParam(required = false) String tradeNo,
                                 @RequestParam BigDecimal refundAmount,
                                 @RequestParam String refundReason) {
        return Result.success(alipayService.refund(orderSn, tradeNo, refundAmount, refundReason));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/queryRefund")
    @Operation(summary = "查询支付宝退款状态")
    public Result<String> queryRefund(@RequestParam String outTradeNo,
                                      @RequestParam String outRequestNo) {
        return Result.success(alipayService.queryRefund(outTradeNo, outRequestNo));
    }

    private Map<String, String> extractParams(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (String name : requestParams.keySet()) {
            params.put(name, request.getParameter(name));
        }
        return params;
    }
}
