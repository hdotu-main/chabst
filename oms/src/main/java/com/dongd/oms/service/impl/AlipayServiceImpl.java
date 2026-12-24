package com.dongd.oms.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradeFastpayRefundQueryRequest;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.request.AlipayTradeWapPayRequest;
import com.alipay.api.response.AlipayTradeFastpayRefundQueryResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.alipay.api.response.AlipayTradeRefundResponse;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.properties.AlipayProperties;
import com.dongd.oms.service.AlipayService;
import com.dongd.oms.service.IOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlipayServiceImpl implements AlipayService {

    private final AlipayProperties alipayProperties;
    private final AlipayClient alipayClient;
    private final IOrderService orderService;

    /**
     * 校验支付宝配置是否完整
     */
    private void validateConfig() {
        if (StrUtil.isBlank(alipayProperties.getGatewayUrl())
                || StrUtil.isBlank(alipayProperties.getAppId())
                || StrUtil.isBlank(alipayProperties.getAppPrivateKey())
                || StrUtil.isBlank(alipayProperties.getAlipayPublicKey())
                || alipayProperties.getAppPrivateKey().contains("你的")
                || alipayProperties.getAlipayPublicKey().contains("支付宝公钥")
                || "你的应用私钥".equals(alipayProperties.getAppPrivateKey().trim())) {
            throw new RuntimeException("支付宝支付尚未配置，请先在 Nacos pay.yml 中配置 app-id、app-private-key、alipay-public-key");
        }
        if (StrUtil.isBlank(alipayProperties.getNotifyUrl())) {
            throw new RuntimeException("支付宝异步回调地址未配置，请检查 Nacos pay.yml 中的 notify-url");
        }
    }

    /**
     * 校验回调/同步跳转中的 app_id 是否属于当前应用
     */
    private boolean checkAppId(Map<String, String> params) {
        String appId = params.get("app_id");
        if (StrUtil.isNotBlank(appId) && !appId.equals(alipayProperties.getAppId())) {
            log.warn("支付宝回调 app_id 不匹配: notifyAppId={}, configAppId={}", appId, alipayProperties.getAppId());
            return false;
        }
        return true;
    }

    private boolean isTradeSuccess(String tradeStatus) {
        return "TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus);
    }

    /**
     * 校验金额是否与订单实付金额一致
     */
    private boolean isAmountMatched(Order order, String notifyAmount) {
        try {
            BigDecimal amount = new BigDecimal(notifyAmount);
            BigDecimal payAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
            return payAmount != null && payAmount.compareTo(amount) == 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public String createPayForm(Order order, boolean mobile) {
        validateConfig();
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        if (order.getStatus() == null || order.getStatus() != 0) {
            throw new RuntimeException("订单状态不允许支付");
        }
        if (order.getPayAmount() == null || order.getPayAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("订单金额异常");
        }
        String subject = "Chabst Mall订单 " + order.getOrderSn();
        String totalAmount = order.getPayAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();

        JSONObject bizContent = new JSONObject();
        bizContent.put("out_trade_no", order.getOrderSn());
        bizContent.put("total_amount", totalAmount);
        bizContent.put("subject", subject);

        String formHtml;
        try {
            if (mobile) {
                AlipayTradeWapPayRequest request = new AlipayTradeWapPayRequest();
                if (StrUtil.isNotBlank(alipayProperties.getNotifyUrl())) {
                    request.setNotifyUrl(alipayProperties.getNotifyUrl());
                }
                if (StrUtil.isNotBlank(alipayProperties.getReturnUrl())) {
                    request.setReturnUrl(alipayProperties.getReturnUrl());
                }
                bizContent.put("product_code", "QUICK_WAP_WAY");
                if (StrUtil.isNotBlank(alipayProperties.getFrontendUrl())) {
                    String quitUrl = StrUtil.removeSuffix(alipayProperties.getFrontendUrl(), "/")
                            + "/order/detail/" + order.getId();
                    bizContent.put("quit_url", quitUrl);
                }
                request.setBizContent(bizContent.toString());
                formHtml = alipayClient.pageExecute(request).getBody();
            } else {
                AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
                if (StrUtil.isNotBlank(alipayProperties.getNotifyUrl())) {
                    request.setNotifyUrl(alipayProperties.getNotifyUrl());
                }
                if (StrUtil.isNotBlank(alipayProperties.getReturnUrl())) {
                    request.setReturnUrl(alipayProperties.getReturnUrl());
                }
                bizContent.put("product_code", "FAST_INSTANT_TRADE_PAY");
                request.setBizContent(bizContent.toString());
                formHtml = alipayClient.pageExecute(request).getBody();
            }
        } catch (AlipayApiException e) {
            log.error("支付宝下单失败: orderSn={}, error={}", order.getOrderSn(), e.getMessage(), e);
            throw new RuntimeException("支付宝下单失败: " + e.getMessage());
        }
        if (StrUtil.isBlank(formHtml)) {
            throw new RuntimeException("支付宝下单失败: 未获取到支付表单");
        }
        log.info("支付宝下单成功: orderSn={}, mobile={}, amount={}", order.getOrderSn(), mobile, totalAmount);
        return formHtml;
    }

    @Override
    public String notify(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return "failure";
        }
        boolean signVerified;
        try {
            signVerified = AlipaySignature.rsaCheckV1(
                    params,
                    alipayProperties.getAlipayPublicKey(),
                    alipayProperties.getCharset(),
                    alipayProperties.getSignType()
            );
        } catch (AlipayApiException e) {
            log.error("支付宝回调签名校验异常", e);
            return "failure";
        }
        if (!signVerified) {
            log.warn("支付宝回调签名校验失败！");
            return "failure";
        }
        if (!checkAppId(params)) {
            return "failure";
        }

        String tradeStatus = params.get("trade_status");
        String outTradeNo = params.get("out_trade_no");
        String tradeNo = params.get("trade_no");
        String totalAmount = params.get("total_amount");
        log.info("支付宝回调通知: orderSn={}, tradeNo={}, tradeStatus={}, totalAmount={}",
                outTradeNo, tradeNo, tradeStatus, totalAmount);

        if (!isTradeSuccess(tradeStatus)) {
            log.warn("支付宝订单未支付成功: orderSn={}, tradeStatus={}", outTradeNo, tradeStatus);
            return "success";
        }
        if (StrUtil.isBlank(outTradeNo)) {
            log.warn("支付宝回调缺少订单号");
            return "failure";
        }
        Order order = orderService.lambdaQuery().eq(Order::getOrderSn, outTradeNo).one();
        if (order == null) {
            log.warn("支付宝回调订单不存在: orderSn={}", outTradeNo);
            return "failure";
        }
        if (!isAmountMatched(order, totalAmount)) {
            log.warn("支付宝回调金额不匹配: orderSn={}, payAmount={}, notifyAmount={}",
                    outTradeNo, order.getPayAmount(), totalAmount);
            return "failure";
        }
        if (order.getStatus() != 0) {
            log.info("支付宝回调订单已处理，跳过: orderSn={}, status={}", outTradeNo, order.getStatus());
            return "success";
        }
        orderService.paySuccessByOrderSn(outTradeNo, (byte) 1, tradeNo);
        log.info("支付宝支付成功处理完成: orderSn={}, tradeNo={}", outTradeNo, tradeNo);
        return "success";
    }

    @Override
    public String handleReturn(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return null;
        }
        try {
            boolean signVerified = AlipaySignature.rsaCheckV1(
                    params,
                    alipayProperties.getAlipayPublicKey(),
                    alipayProperties.getCharset(),
                    alipayProperties.getSignType()
            );
            if (!signVerified) {
                log.warn("支付宝同步跳转签名校验失败");
                return null;
            }
        } catch (AlipayApiException e) {
            log.error("支付宝同步跳转签名校验异常", e);
            return null;
        }
        if (!checkAppId(params)) {
            return null;
        }
        String outTradeNo = params.get("out_trade_no");
        if (StrUtil.isBlank(outTradeNo)) {
            return null;
        }
        Order order = orderService.lambdaQuery().eq(Order::getOrderSn, outTradeNo).one();
        if (order == null) {
            log.warn("支付宝同步跳转订单不存在: orderSn={}", outTradeNo);
            return null;
        }
        // 不直接信任同步跳转的参数，主动向支付宝查询确认交易状态
        try {
            query(outTradeNo, params.get("trade_no"));
        } catch (Exception e) {
            log.warn("支付宝同步跳转主动查询失败: orderSn={}, error={}", outTradeNo, e.getMessage());
        }
        return outTradeNo;
    }

    @Override
    public String query(String outTradeNo, String tradeNo) {
        validateConfig();
        if (StrUtil.isBlank(outTradeNo) && StrUtil.isBlank(tradeNo)) {
            throw new RuntimeException("订单号和支付宝交易号不能同时为空");
        }
        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        JSONObject bizContent = new JSONObject();
        if (StrUtil.isNotBlank(outTradeNo)) {
            bizContent.put("out_trade_no", outTradeNo);
        }
        if (StrUtil.isNotBlank(tradeNo)) {
            bizContent.put("trade_no", tradeNo);
        }
        request.setBizContent(bizContent.toString());
        AlipayTradeQueryResponse response;
        try {
            response = alipayClient.execute(request);
        } catch (AlipayApiException e) {
            log.error("查询支付宝交易异常: outTradeNo={}, error={}", outTradeNo, e.getMessage(), e);
            throw new RuntimeException("查询支付宝交易失败: " + e.getMessage());
        }
        if (response == null) {
            return null;
        }
        if (!response.isSuccess()) {
            log.warn("查询支付宝交易失败: outTradeNo={}, code={}, subCode={}, subMsg={}",
                    outTradeNo, response.getCode(), response.getSubCode(), response.getSubMsg());
            return null;
        }
        String tradeStatus = response.getTradeStatus();
        log.info("查询支付宝交易成功: outTradeNo={}, tradeNo={}, tradeStatus={}",
                outTradeNo, response.getTradeNo(), tradeStatus);
        if (isTradeSuccess(tradeStatus) && StrUtil.isNotBlank(response.getOutTradeNo())) {
            Order order = orderService.lambdaQuery()
                    .eq(Order::getOrderSn, response.getOutTradeNo())
                    .one();
            if (order == null) {
                log.warn("支付宝交易对应订单不存在: orderSn={}", response.getOutTradeNo());
                return tradeStatus;
            }
            if (!isAmountMatched(order, response.getTotalAmount())) {
                log.warn("支付宝交易金额与订单金额不一致: orderSn={}, orderAmount={}, tradeAmount={}",
                        response.getOutTradeNo(), order.getPayAmount(), response.getTotalAmount());
                return tradeStatus;
            }
            orderService.paySuccessByOrderSn(response.getOutTradeNo(), (byte) 1, response.getTradeNo());
        }
        return tradeStatus;
    }

    @Override
    public String refund(String orderSn, String tradeNo, BigDecimal refundAmount, String refundReason) {
        validateConfig();
        if (refundAmount == null || refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("退款金额必须大于0");
        }
        if (StrUtil.isBlank(orderSn) && StrUtil.isBlank(tradeNo)) {
            throw new RuntimeException("订单号和支付宝交易号不能同时为空");
        }
        AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
        JSONObject bizContent = new JSONObject();
        if (StrUtil.isNotBlank(orderSn)) {
            bizContent.put("out_trade_no", orderSn);
        }
        if (StrUtil.isNotBlank(tradeNo)) {
            bizContent.put("trade_no", tradeNo);
        }
        bizContent.put("refund_amount", refundAmount.setScale(2, RoundingMode.HALF_UP).toPlainString());
        if (StrUtil.isNotBlank(refundReason)) {
            bizContent.put("refund_reason", refundReason);
        }
        String outRequestNo = orderSn + "_REFUND_" + refundAmount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        bizContent.put("out_request_no", outRequestNo);
        request.setBizContent(bizContent.toString());
        try {
            AlipayTradeRefundResponse response = alipayClient.execute(request);
            if (response.isSuccess()) {
                log.info("支付宝退款成功: orderSn={}, outRequestNo={}", orderSn, outRequestNo);
                return outRequestNo;
            }
            log.error("支付宝退款失败: orderSn={}, code={}, subMsg={}", orderSn, response.getSubCode(), response.getSubMsg());
            throw new RuntimeException("支付宝退款失败: " + response.getSubMsg());
        } catch (AlipayApiException e) {
            log.error("支付宝退款异常: orderSn={}", orderSn, e);
            throw new RuntimeException("支付宝退款失败: " + e.getMessage());
        }
    }

    @Override
    public String queryRefund(String outTradeNo, String outRequestNo) {
        validateConfig();
        AlipayTradeFastpayRefundQueryRequest request = new AlipayTradeFastpayRefundQueryRequest();
        JSONObject bizContent = new JSONObject();
        bizContent.put("out_trade_no", outTradeNo);
        bizContent.put("out_request_no", outRequestNo);
        request.setBizContent(bizContent.toString());
        try {
            AlipayTradeFastpayRefundQueryResponse response = alipayClient.execute(request);
            if (response.isSuccess()) {
                log.info("查询支付宝退款成功: orderSn={}, refundStatus={}", outTradeNo, response.getRefundStatus());
                return response.getRefundStatus();
            }
            log.error("查询支付宝退款失败: orderSn={}, subMsg={}", outTradeNo, response.getSubMsg());
            return null;
        } catch (AlipayApiException e) {
            log.error("查询支付宝退款异常: orderSn={}", outTradeNo, e);
            return null;
        }
    }
}
