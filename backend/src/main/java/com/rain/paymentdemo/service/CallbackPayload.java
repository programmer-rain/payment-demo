/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

public record CallbackPayload(String orderNo, String channelTradeNo, String amountFen, String result) {
}
