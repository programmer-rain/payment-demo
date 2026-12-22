/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import java.util.UUID;

public final class OrderNumbers {

    private OrderNumbers() {
    }

    public static String payment() {
        return "P" + token();
    }

    public static String channel() {
        return "CH" + token();
    }

    public static String ledger() {
        return "L" + token();
    }

    public static String refund() {
        return "R" + token();
    }

    public static String nonce() {
        return UUID.randomUUID().toString();
    }

    private static String token() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
