package com.dongd.common.constant;

/**
 * 安全相关常量
 */
public class SecurityConstant {

    /**
     * 内部服务调用密钥（生产环境应从配置中心读取）
     */
    public static final String INTERNAL_SERVICE_SECRET = "your-internal-service-secret-key-change-in-production";

    /**
     * 内部请求标识Header
     */
    public static final String INTERNAL_REQUEST_HEADER = "X-Internal-Request";

    /**
     * 内部请求签名Header
     */
    public static final String INTERNAL_SIGNATURE_HEADER = "X-Internal-Signature";

    /**
     * 内部请求时间戳Header
     */
    public static final String INTERNAL_TIMESTAMP_HEADER = "X-Internal-Timestamp";

    /**
     * 签名有效期（毫秒）- 5分钟
     */
    public static final long SIGNATURE_VALIDITY = 5 * 60 * 1000;
}
