package com.dongd.gateway;

import org.apache.seata.spring.boot.autoconfigure.SeataAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

@EnableDiscoveryClient
@ComponentScan(
        basePackages = {
                "com.dongd.gateway",
                "com.dongd.common.handler",
                "com.dongd.common.util",
                "com.dongd.common.valid",
                "com.dongd.common.validator"
        },
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.REGEX,
                pattern = {
                        "com\\.dongd\\.common\\.handler\\.AutoFillHandler",
                        "com\\.dongd\\.common\\.config\\.MybatisPlusConfig",
                        "com\\.dongd\\.common\\.config\\.MinioConfig",
                        "com\\.dongd\\.common\\.util\\.CacheUtil",
                        "com\\.dongd\\.common\\.util\\.MinioUtil",
                        "com\\.dongd\\.common\\.util\\.QueryObjectAccessor",
                }
        )
)
@SpringBootApplication(exclude = {SeataAutoConfiguration.class})
public class GatewayApplication {

    static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
