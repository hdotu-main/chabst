package com.dongd.oms.service;

import java.math.BigDecimal;

/**
 * 微信支付服务接口
 *
 * @author Ascence
 * @since 2026-02-01
 */
public interface WeChatPayService {

    /**
     * Native扫码支付
     *
     * @param orderSn     订单号
     * @param amount      支付金额（元）
     * @param description 商品描述
     * @return 二维码链接
     */
    String nativePay(String orderSn, BigDecimal amount, String description);

    /**
     * JSAPI支付（小程序、公众号）
     *
     * @param orderSn     订单号
     * @param amount      支付金额（元）
     * @param description 商品描述
     * @param openid      用户openid
     * @return 预支付交易会话标识
     */
    String jsapiPay(String orderSn, BigDecimal amount, String description, String openid);

    /**
     * H5支付
     *
     * @param orderSn     订单号
     * @param amount      支付金额（元）
     * @param description 商品描述
     * @param clientIp    用户客户端IP
     * @return 支付跳转链接
     */
    String h5Pay(String orderSn, BigDecimal amount, String description, String clientIp);

    /**
     * 查询订单支付状态，支付成功时同步订单状态
     *
     * @param orderSn 订单号
     * @return 微信交易状态
     */
    String queryOrder(String orderSn);

    /**
     * 处理支付回调
     *
     * @param body 回调请求体
     * @return 回调响应
     */
    String notify(String body);

    /**
     * 退款
     *
     * @param orderSn       订单号
     * @param transactionId 微信交易号（可选）
     * @param refundAmount  退款金额（元）
     * @param refundReason  退款原因
     * @return 退款单号
     */
    String refund(String orderSn, String transactionId, BigDecimal refundAmount, String refundReason);

    /**
     * 查询退款
     *
     * @param outRefundNo 退款单号
     * @return 退款状态
     */
    String queryRefund(String outRefundNo);
}
