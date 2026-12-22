/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.Refund;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class EventPayloads {

    private final ObjectMapper objectMapper;

    public EventPayloads(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String payment(Payment payment) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderNo", payment.getOrderNo());
        payload.put("merchantOrderNo", payment.getMerchantOrderNo());
        payload.put("amountFen", Long.toString(payment.getAmountFen()));
        payload.put("status", payment.getStatus().name());
        return write(payload);
    }

    public String refund(Payment payment, Refund refund) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderNo", payment.getOrderNo());
        payload.put("refundNo", refund.getRefundNo());
        payload.put("amountFen", Long.toString(refund.getAmountFen()));
        return write(payload);
    }

    private String write(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize outbox payload", e);
        }
    }
}
