/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "payment_callbacks", indexes = @Index(name = "idx_callback_order", columnList = "orderNo"))
public class PaymentCallback {

    @Id
    @Column(length = 80)
    private String nonce;

    @Column(nullable = false, length = 40)
    private String orderNo;

    @Column(nullable = false, length = 20)
    private String result;

    @Column(nullable = false, length = 64)
    private String payloadHash;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected PaymentCallback() {
    }

    public PaymentCallback(String nonce, String orderNo, String result, String payloadHash) {
        this.nonce = nonce;
        this.orderNo = orderNo;
        this.result = result;
        this.payloadHash = payloadHash;
        this.createdAt = Instant.now();
    }

    public String getNonce() { return nonce; }
    public String getOrderNo() { return orderNo; }
    public String getResult() { return result; }
    public String getPayloadHash() { return payloadHash; }
    public Instant getCreatedAt() { return createdAt; }
}
