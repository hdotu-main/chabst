package com.dongd.oms.service;

import com.dongd.oms.pojo.entity.Order;

import java.math.BigDecimal;
import java.util.Map;

public interface AlipayService {

    /**
     * 创建支付宝支付表单HTML（电脑网站支付 / 手机网站支付）
     *
     * @param order  订单
     * @param mobile 是否手机网站支付
     * @return 自动跳转支付宝网关的表单HTML
     */
    String createPayForm(Order order, boolean mobile);

    /**
     * 处理支付宝异步回调
     *
     * @param params 回调参数
     * @return success / failure
     */
    String notify(Map<String, String> params);

    /**
     * 处理支付宝同步跳转，校验签名并确认订单支付状态
     *
     * @param params 同步跳转参数
     * @return 校验通过返回订单号，否则返回 null
     */
    String handleReturn(Map<String, String> params);

    /**
     * 查询支付宝交易状态，支付成功时同步订单状态
     *
     * @param outTradeNo 商户订单号
     * @param tradeNo    支付宝交易号
     * @return 支付宝交易状态
     */
    String query(String outTradeNo, String tradeNo);

    /**
     * 支付宝退款
     *
     * @param orderSn      订单号
     * @param tradeNo      支付宝交易号（可选）
     * @param refundAmount 退款金额（元）
     * @param refundReason 退款原因
     * @return 退款请求单号
     */
    String refund(String orderSn, String tradeNo, BigDecimal refundAmount, String refundReason);

    /**
     * 查询退款状态
     *
     * @param outTradeNo   订单号
     * @param outRequestNo 退款请求号
     * @return 退款状态
     */
    String queryRefund(String outTradeNo, String outRequestNo);
}
