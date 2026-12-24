package com.dongd.oms.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 微信支付配置属性
 *
 * @author Ascence
 * @since 2026-02-01
 */
@Data
@Component
@ConfigurationProperties(prefix = "wechatpay")
public class WeChatPayProperties {

    /**
     * 公众号/小程序AppID
     */
    private String appId;

    /**
     * 商户号
     */
    private String mchId;

    /**
     * API V3 密钥
     */
    private String apiV3Key;

    /**
     * 商户序列号
     */
    private String certSerialNo;

    /**
     * 证书路径（不配置则不使用证书）
     */
    private String certPath;

    /**
     * 私钥路径
     */
    private String privateKeyPath;

    /**
     * 异步回调通知地址
     */
    private String notifyUrl;

    /**
     * 退款通知地址
     */
    private String refundNotifyUrl;

    /**
     * 前端站点地址，用于支付完成后跳转回前端页面
     */
    private String frontendUrl;
}
