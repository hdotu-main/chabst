package com.dongd.oms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;

@EnableFeignClients("com.dongd.oms.feign")
@EnableDiscoveryClient
@SpringBootApplication
@MapperScan("com.dongd.oms.mapper")
@ComponentScan(basePackages = {"com.dongd.common", "com.dongd.oms"})
public class OmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(OmsApplication.class, args);
    }

}
