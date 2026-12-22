/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.config;

import com.rain.paymentdemo.domain.AccountBalance;
import com.rain.paymentdemo.repository.AccountBalanceRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Clock;

@Configuration
public class ApplicationConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    ApplicationRunner demoDataInitializer(AccountBalanceRepository balanceRepository) {
        return args -> {
            if (!balanceRepository.existsById("demo-user")) {
                balanceRepository.save(new AccountBalance("demo-user", 1_000_000));
            }
        };
    }

    @Bean
    WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins("http://localhost", "http://127.0.0.1",
                                "http://localhost:80", "http://127.0.0.1:80")
                        .allowedMethods("GET", "POST", "OPTIONS")
                        .allowedHeaders("Content-Type", "Idempotency-Key", "X-Trace-Id",
                                "X-Timestamp", "X-Nonce", "X-Signature");
            }
        };
    }
}
