package com.shipin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.EnableEurekaClient;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableEurekaClient
@ComponentScan(basePackages = {"com.shipin", "com.shipin.common"})
@MapperScan("com.shipin.common.mappers")
@EnableAspectJAutoProxy
@EnableScheduling
public class ShipinApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShipinApplication.class, args);
    }

}