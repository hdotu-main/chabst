package com.dongd.pms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;

@EnableFeignClients("com.dongd.pms.feign")
@EnableDiscoveryClient
@SpringBootApplication
@MapperScan("com.dongd.pms.mapper")
@ComponentScan(basePackages = {"com.dongd.common", "com.dongd.pms"})
public class PmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(PmsApplication.class, args);
    }
}
