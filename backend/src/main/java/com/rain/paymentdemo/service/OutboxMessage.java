/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

public record OutboxMessage(Long eventId, String eventType, String orderNo, String payload) {
}
