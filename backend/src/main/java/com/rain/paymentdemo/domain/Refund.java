/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "refunds",
        uniqueConstraints = @UniqueConstraint(name = "uk_refund_idempotency", columnNames = {"orderNo", "idempotencyKey"}),
        indexes = @Index(name = "idx_refund_order", columnList = "orderNo"))
public class Refund {

    @Id
    @Column(length = 40)
    private String refundNo;

    @Column(nullable = false, length = 40)
    private String orderNo;

    @Column(nullable = false, length = 128)
    private String idempotencyKey;

    @Column(nullable = false, length = 64)
    private String requestFingerprint;

    @Column(nullable = false)
    private long amountFen;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RefundStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Refund() {
    }

    public Refund(String refundNo, String orderNo, String idempotencyKey,
                  String requestFingerprint, long amountFen) {
        this.refundNo = refundNo;
        this.orderNo = orderNo;
        this.idempotencyKey = idempotencyKey;
        this.requestFingerprint = requestFingerprint;
        this.amountFen = amountFen;
        this.status = RefundStatus.REFUNDING;
        this.createdAt = Instant.now();
    }

    public String getRefundNo() { return refundNo; }
    public String getOrderNo() { return orderNo; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getRequestFingerprint() { return requestFingerprint; }
    public long getAmountFen() { return amountFen; }
    public RefundStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void markRefunded() {
        this.status = RefundStatus.REFUNDED;
    }
}
