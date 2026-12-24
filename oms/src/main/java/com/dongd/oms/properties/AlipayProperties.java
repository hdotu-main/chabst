package com.dongd.oms.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "alipay")
public class AlipayProperties {

    private String gatewayUrl;

    private String appId;

    private String appPrivateKey;

    private String alipayPublicKey;

    private String returnUrl;

    private String notifyUrl;

    private String format;

    private String charset;

    private String signType;

    /**
     * 前端站点地址，用于支付完成后跳转回前端页面
     */
    private String frontendUrl;
}