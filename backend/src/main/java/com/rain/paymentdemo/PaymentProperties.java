/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment")
public record PaymentProperties(
        String hmacSecret,
        long callbackMaxSkewSeconds,
        long autoQueryAfterSeconds,
        Scheduling scheduling
) {
    public record Scheduling(boolean enabled, long outboxFixedDelayMs, long autoQueryFixedDelayMs) {
    }
}
