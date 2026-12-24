package com.dongd.oms.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.dongd.common.util.UserHolder;
import com.dongd.oms.pojo.entity.Order;
import com.dongd.oms.properties.WeChatPayProperties;
import com.dongd.oms.service.IOrderService;
import com.dongd.oms.service.WeChatPayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.PrivateKey;

/**
 * 微信支付服务实现类（不使用SDK，直接调用API）
 *
 * @author Ascence
 * @since 2026-02-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WeChatPayServiceImpl implements WeChatPayService {

    private static final String BASE_URL = "https://api.mch.weixin.qq.com/v3/pay/transactions/";

    private final WeChatPayProperties properties;
    private final IOrderService orderService;

    /**
     * 校验微信支付配置是否完整
     */
    private void validateConfig() {
        if (StrUtil.isBlank(properties.getAppId())
                || StrUtil.isBlank(properties.getMchId())
                || StrUtil.isBlank(properties.getApiV3Key())
                || StrUtil.isBlank(properties.getCertSerialNo())
                || StrUtil.isBlank(properties.getPrivateKeyPath())
                || "your_app_id".equals(properties.getAppId())
                || "your_merchant_id".equals(properties.getMchId())
                || "your_api_v3_key".equals(properties.getApiV3Key())
                || "your_cert_serial_no".equals(properties.getCertSerialNo())) {
            throw new RuntimeException("微信支付尚未配置，请先在 Nacos pay.yml 中配置 app-id、mch-id、api-v3-key、cert-serial-no、private-key-path");
        }
        if (StrUtil.isBlank(properties.getNotifyUrl()) || properties.getNotifyUrl().contains("your-domain.com")) {
            throw new RuntimeException("微信支付回调地址未配置，请先在 Nacos pay.yml 中配置 notify-url");
        }
        Path keyPath = Paths.get(properties.getPrivateKeyPath());
        if (!Files.isReadable(keyPath)) {
            throw new RuntimeException("微信支付商户私钥文件不存在或不可读: " + properties.getPrivateKeyPath());
        }
    }

    /**
     * 校验订单归属、状态与金额
     */
    private Order validateOrder(String orderSn, BigDecimal amount) {
        if (StrUtil.isBlank(orderSn)) {
            throw new RuntimeException("订单号不能为空");
        }
        Order order = orderService.lambdaQuery().eq(Order::getOrderSn, orderSn).one();
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        Long currentUserId = UserHolder.getUserId();
        if (currentUserId != null && !currentUserId.equals(order.getMemberId())) {
            throw new RuntimeException("订单不是你的");
        }
        if (order.getStatus() == null || order.getStatus() != 0) {
            throw new RuntimeException("订单状态不允许支付");
        }
        BigDecimal payAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        if (payAmount == null || payAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("订单金额异常");
        }
        if (amount == null || payAmount.compareTo(amount) != 0) {
            throw new RuntimeException("支付金额与订单金额不一致");
        }
        return order;
    }

    /**
     * 元转分，四舍五入后精确转换
     */
    private int toFen(BigDecimal amount) {
        if (amount == null) {
            throw new RuntimeException("金额不能为空");
        }
        try {
            return amount.setScale(2, RoundingMode.HALF_UP).movePointRight(2).intValueExact();
        } catch (ArithmeticException e) {
            throw new RuntimeException("金额格式不正确");
        }
    }

    @Override
    public String nativePay(String orderSn, BigDecimal amount, String description) {
        validateConfig();
        validateOrder(orderSn, amount);
        JSONObject body = buildBaseBody(orderSn, amount, description);

        String result = doPost(BASE_URL + "native", body);
        JSONObject json = JSONUtil.parseObj(result);
        if (json.containsKey("code_url")) {
            return json.getStr("code_url");
        }
        log.error("微信Native支付失败: orderSn={}, result={}", orderSn, result);
        throw new RuntimeException("微信Native支付失败: " + json.getStr("message"));
    }

    @Override
    public String jsapiPay(String orderSn, BigDecimal amount, String description, String openid) {
        validateConfig();
        validateOrder(orderSn, amount);
        if (StrUtil.isBlank(openid)) {
            throw new RuntimeException("用户openid不能为空");
        }
        JSONObject body = buildBaseBody(orderSn, amount, description);
        JSONObject payer = new JSONObject();
        payer.put("openid", openid);
        body.put("payer", payer);

        String result = doPost(BASE_URL + "jsapi", body);
        JSONObject json = JSONUtil.parseObj(result);
        if (json.containsKey("prepay_id")) {
            return json.getStr("prepay_id");
        }
        log.error("微信JSAPI支付失败: orderSn={}, result={}", orderSn, result);
        throw new RuntimeException("微信JSAPI支付失败: " + json.getStr("message"));
    }

    @Override
    public String h5Pay(String orderSn, BigDecimal amount, String description, String clientIp) {
        validateConfig();
        Order order = validateOrder(orderSn, amount);
        JSONObject body = buildBaseBody(orderSn, amount, description);

        JSONObject sceneInfo = new JSONObject();
        sceneInfo.put("payer_client_ip", StrUtil.isNotBlank(clientIp) ? clientIp : "127.0.0.1");
        JSONObject h5Info = new JSONObject();
        h5Info.put("type", "Wap");
        sceneInfo.put("h5_info", h5Info);
        body.put("scene_info", sceneInfo);

        String result = doPost(BASE_URL + "h5", body);
        JSONObject json = JSONUtil.parseObj(result);
        if (!json.containsKey("h5_url")) {
            log.error("微信H5支付失败: orderSn={}, result={}", orderSn, result);
            throw new RuntimeException("微信H5支付失败: " + json.getStr("message"));
        }
        String h5Url = json.getStr("h5_url");
        if (StrUtil.isNotBlank(properties.getFrontendUrl()) && !h5Url.contains("redirect_url=")) {
            String redirectUrl = StrUtil.removeSuffix(properties.getFrontendUrl(), "/")
                    + "/order/detail/" + order.getId() + "?payResult=success";
            h5Url = h5Url + (h5Url.contains("?") ? "&" : "?")
                    + "redirect_url=" + URLEncoder.encode(redirectUrl, StandardCharsets.UTF_8);
        }
        return h5Url;
    }

    @Override
    public String queryOrder(String orderSn) {
        validateConfig();
        if (StrUtil.isBlank(orderSn)) {
            throw new RuntimeException("订单号不能为空");
        }
        Order order = orderService.lambdaQuery().eq(Order::getOrderSn, orderSn).one();
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        String url = BASE_URL + "out-trade-no/" + orderSn + "?mchid=" + properties.getMchId();
        String result = doGet(url);
        JSONObject json = JSONUtil.parseObj(result);
        if (json.containsKey("code")) {
            log.warn("查询微信订单失败: orderSn={}, result={}", orderSn, result);
            return null;
        }
        String tradeState = json.getStr("trade_state");
        log.info("查询微信订单成功: orderSn={}, tradeState={}", orderSn, tradeState);
        if (!"SUCCESS".equals(tradeState)) {
            return tradeState;
        }
        String appid = json.getStr("appid");
        String mchid = json.getStr("mchid");
        if ((StrUtil.isNotBlank(appid) && !properties.getAppId().equals(appid))
                || (StrUtil.isNotBlank(mchid) && !properties.getMchId().equals(mchid))) {
            log.warn("微信订单商户信息不匹配: orderSn={}, appid={}, mchid={}", orderSn, appid, mchid);
            return tradeState;
        }
        JSONObject amountObj = json.getJSONObject("amount");
        Integer notifyTotal = amountObj != null ? amountObj.getInt("total") : null;
        BigDecimal payAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        Integer expectedTotal = toFen(payAmount);
        if (notifyTotal == null || !notifyTotal.equals(expectedTotal)) {
            log.warn("微信订单金额不匹配: orderSn={}, expected={}, actual={}", orderSn, expectedTotal, notifyTotal);
            return tradeState;
        }
        orderService.paySuccessByOrderSn(orderSn, (byte) 2, json.getStr("transaction_id"));
        return tradeState;
    }

    @Override
    public String notify(String body) {
        try {
            if (StrUtil.isBlank(properties.getApiV3Key()) || "your_api_v3_key".equals(properties.getApiV3Key())) {
                log.error("微信支付回调失败: 未配置 api-v3-key");
                return buildFailResponse();
            }
            JSONObject notifyData = JSONUtil.parseObj(body);
            String eventType = notifyData.getStr("event_type");
            if (StrUtil.isNotBlank(eventType) && !"TRANSACTION.SUCCESS".equals(eventType)) {
                log.info("微信支付回调忽略非支付成功事件: eventType={}", eventType);
                return buildSuccessResponse();
            }
            JSONObject resource = notifyData.getJSONObject("resource");
            if (resource == null) {
                log.error("微信支付回调数据格式错误: {}", body);
                return buildFailResponse();
            }
            String associatedData = resource.getStr("associated_data", "");
            String nonce = resource.getStr("nonce");
            String ciphertext = resource.getStr("ciphertext");
            String decryptedData = decryptAesGcm(associatedData, nonce, ciphertext, properties.getApiV3Key());
            JSONObject decryptedDataObj = JSONUtil.parseObj(decryptedData);

            String outTradeNo = decryptedDataObj.getStr("out_trade_no");
            String tradeState = decryptedDataObj.getStr("trade_state");
            String transactionId = decryptedDataObj.getStr("transaction_id");
            log.info("微信支付回调: orderSn={}, tradeNo={}, tradeState={}", outTradeNo, transactionId, tradeState);

            if (!"SUCCESS".equals(tradeState)) {
                return buildSuccessResponse();
            }
            String appid = decryptedDataObj.getStr("appid");
            String mchid = decryptedDataObj.getStr("mchid");
            if ((StrUtil.isNotBlank(appid) && !properties.getAppId().equals(appid))
                    || (StrUtil.isNotBlank(mchid) && !properties.getMchId().equals(mchid))) {
                log.warn("微信支付回调商户信息不匹配: orderSn={}, appid={}, mchid={}", outTradeNo, appid, mchid);
                return buildFailResponse();
            }
            Order order = orderService.lambdaQuery().eq(Order::getOrderSn, outTradeNo).one();
            if (order == null) {
                log.warn("微信支付回调: 订单不存在: {}", outTradeNo);
                return buildFailResponse();
            }
            if (order.getStatus() != 0) {
                log.info("微信支付回调: 订单已处理，跳过重复处理: orderSn={}, status={}", outTradeNo, order.getStatus());
                return buildSuccessResponse();
            }
            JSONObject amountObj = decryptedDataObj.getJSONObject("amount");
            Integer notifyTotal = amountObj != null ? amountObj.getInt("total") : null;
            BigDecimal payAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
            int expectedTotal = toFen(payAmount);
            if (notifyTotal == null || notifyTotal != expectedTotal) {
                log.warn("微信支付回调金额不匹配: orderSn={}, expected={}, notify={}", outTradeNo, expectedTotal, notifyTotal);
                return buildFailResponse();
            }
            orderService.paySuccessByOrderSn(outTradeNo, (byte) 2, transactionId);
            log.info("微信支付成功处理完成: orderSn={}, tradeNo={}", outTradeNo, transactionId);
            return buildSuccessResponse();
        } catch (Exception e) {
            log.error("微信支付回调处理失败", e);
            return buildFailResponse();
        }
    }

    @Override
    public String refund(String orderSn, String transactionId, BigDecimal refundAmount, String refundReason) {
        validateConfig();
        Order order = orderService.lambdaQuery().eq(Order::getOrderSn, orderSn).one();
        if (order == null) {
            throw new RuntimeException("订单不存在: " + orderSn);
        }
        if (refundAmount == null || refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("退款金额必须大于0");
        }
        BigDecimal payAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        if (refundAmount.compareTo(payAmount) > 0) {
            throw new RuntimeException("退款金额不能超过实付金额");
        }
        int totalAmount = toFen(payAmount);
        int refundAmountInt = toFen(refundAmount);

        JSONObject body = new JSONObject();
        if (StrUtil.isNotBlank(transactionId)) {
            body.put("transaction_id", transactionId);
        } else {
            body.put("out_trade_no", orderSn);
        }
        String outRefundNo = orderSn + "_REFUND_" + System.currentTimeMillis();
        body.put("out_refund_no", outRefundNo);
        if (StrUtil.isNotBlank(refundReason)) {
            body.put("reason", refundReason);
        }
        if (StrUtil.isNotBlank(properties.getRefundNotifyUrl()) && !properties.getRefundNotifyUrl().contains("your-domain.com")) {
            body.put("notify_url", properties.getRefundNotifyUrl());
        }
        JSONObject amountObj = new JSONObject();
        amountObj.put("refund", refundAmountInt);
        amountObj.put("total", totalAmount);
        amountObj.put("currency", "CNY");
        body.put("amount", amountObj);

        String result = doPost("https://api.mch.weixin.qq.com/v3/refund/domestic/refunds", body);
        JSONObject json = JSONUtil.parseObj(result);
        if (json.containsKey("refund_id")) {
            log.info("微信退款成功: orderSn={}, outRefundNo={}, refundId={}", orderSn, outRefundNo, json.getStr("refund_id"));
            return json.getStr("refund_id");
        }
        log.error("微信退款失败: orderSn={}, result={}", orderSn, result);
        throw new RuntimeException("微信退款失败: " + json.getStr("message"));
    }

    @Override
    public String queryRefund(String outRefundNo) {
        validateConfig();
        try {
            String result = doGet("https://api.mch.weixin.qq.com/v3/refund/domestic/refunds/" + outRefundNo);
            JSONObject json = JSONUtil.parseObj(result);
            if (json.containsKey("code")) {
                log.warn("查询微信退款失败: outRefundNo={}, result={}", outRefundNo, result);
                return null;
            }
            return json.getStr("status");
        } catch (Exception e) {
            log.error("查询退款失败: outRefundNo={}, error={}", outRefundNo, e.getMessage());
            return null;
        }
    }

    /**
     * 构造统一下单基础参数
     */
    private JSONObject buildBaseBody(String orderSn, BigDecimal amount, String description) {
        JSONObject body = new JSONObject();
        body.put("appid", properties.getAppId());
        body.put("mchid", properties.getMchId());
        body.put("out_trade_no", orderSn);
        body.put("description", StrUtil.isNotBlank(description) ? description : "Chabst Mall订单 " + orderSn);
        body.put("notify_url", properties.getNotifyUrl());
        JSONObject amountObj = new JSONObject();
        amountObj.put("total", toFen(amount));
        amountObj.put("currency", "CNY");
        body.put("amount", amountObj);
        return body;
    }

    /**
     * 发送POST请求
     */
    private String doPost(String url, JSONObject body) {
        try {
            String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
            String nonceStr = RandomUtil.randomString(32);
            String bodyStr = body.toString();
            String authorization = buildAuthorization("POST", url, timestamp, nonceStr, bodyStr);
            HttpResponse response = HttpRequest.post(url)
                    .header("Authorization", authorization)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("User-Agent", properties.getAppId())
                    .body(bodyStr)
                    .timeout(10000)
                    .execute();
            String result = response.body();
            log.info("微信支付请求: url={}, status={}, result={}", url, response.getStatus(), result);
            return result;
        } catch (Exception e) {
            log.error("微信支付请求失败: url={}, error={}", url, e.getMessage(), e);
            throw new RuntimeException("微信支付请求失败: " + e.getMessage());
        }
    }

    /**
     * 发送GET请求
     */
    private String doGet(String url) {
        try {
            String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
            String nonceStr = RandomUtil.randomString(32);
            String authorization = buildAuthorization("GET", url, timestamp, nonceStr, "");
            HttpResponse response = HttpRequest.get(url)
                    .header("Authorization", authorization)
                    .header("Accept", "application/json")
                    .header("User-Agent", properties.getAppId())
                    .timeout(10000)
                    .execute();
            return response.body();
        } catch (Exception e) {
            log.error("微信支付请求失败: url={}, error={}", url, e.getMessage(), e);
            throw new RuntimeException("微信支付请求失败: " + e.getMessage());
        }
    }

    /**
     * 构建签名
     */
    private String buildSignature(String method, String url, String timestamp, String nonceStr, String body) {
        int pathStart = url.indexOf("/", 8);
        String canonicalUrl = pathStart > 0 ? url.substring(pathStart) : url;
        String message = method + "\n" + canonicalUrl + "\n" + timestamp + "\n" + nonceStr + "\n" + body + "\n";
        return sign(message);
    }

    /**
     * RSA签名
     */
    private String sign(String message) {
        try {
            byte[] keyBytes = Files.readAllBytes(Paths.get(properties.getPrivateKeyPath()));
            String privateKey = new String(keyBytes, StandardCharsets.UTF_8);
            privateKey = privateKey.replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");
            java.security.KeyFactory keyFactory = java.security.KeyFactory.getInstance("RSA");
            java.security.spec.PKCS8EncodedKeySpec keySpec = new java.security.spec.PKCS8EncodedKeySpec(
                    java.util.Base64.getDecoder().decode(privateKey));
            PrivateKey privateKeyObj = keyFactory.generatePrivate(keySpec);
            java.security.Signature signature = java.security.Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKeyObj);
            signature.update(message.getBytes(StandardCharsets.UTF_8));
            return java.util.Base64.getEncoder().encodeToString(signature.sign());
        } catch (Exception e) {
            throw new RuntimeException("RSA签名失败", e);
        }
    }

    /**
     * 构建Authorization头
     */
    private String buildAuthorization(String method, String url, String timestamp, String nonceStr, String body) {
        String signature = buildSignature(method, url, timestamp, nonceStr, body);
        return "WECHATPAY2-SHA256-RSA2048 " +
                "mchid=\"" + properties.getMchId() + "\"," +
                "nonce_str=\"" + nonceStr + "\"," +
                "timestamp=\"" + timestamp + "\"," +
                "serial_no=\"" + properties.getCertSerialNo() + "\"," +
                "signature=\"" + signature + "\"";
    }

    /**
     * AES-GCM解密
     */
    private String decryptAesGcm(String associatedData, String nonce, String ciphertext, String apiKey) {
        try {
            byte[] associatedDataBytes = associatedData.getBytes(StandardCharsets.UTF_8);
            byte[] nonceBytes = nonce.getBytes(StandardCharsets.UTF_8);
            byte[] ciphertextBytes = java.util.Base64.getDecoder().decode(ciphertext);
            byte[] keyBytes = apiKey.getBytes(StandardCharsets.UTF_8);
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, "AES");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(128, nonceBytes);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);
            cipher.updateAAD(associatedDataBytes);
            byte[] decrypted = cipher.doFinal(ciphertextBytes);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("AES-GCM解密失败", e);
        }
    }

    private String buildSuccessResponse() {
        JSONObject response = new JSONObject();
        response.put("code", "SUCCESS");
        response.put("message", "成功");
        return response.toString();
    }

    private String buildFailResponse() {
        JSONObject response = new JSONObject();
        response.put("code", "FAIL");
        response.put("message", "失败");
        return response.toString();
    }
}
