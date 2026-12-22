/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

public record SignedCallback(String rawBody, String timestamp, String nonce, String signature) {
}
