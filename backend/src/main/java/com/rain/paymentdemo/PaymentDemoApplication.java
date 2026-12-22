/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class PaymentDemoApplication {

    public static final String WECHAT_MARK = "更多项目，请关注公众号：Rain的Java大神之路";
    private static final Logger log = LoggerFactory.getLogger(PaymentDemoApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(PaymentDemoApplication.class, args);
        log.info(WECHAT_MARK);
    }
}
