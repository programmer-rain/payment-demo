/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @Column(length = 40)
    private String orderNo;

    @Column(nullable = false, unique = true, length = 80)
    private String merchantOrderNo;

    @Column(nullable = false, length = 80)
    private String userId;

    @Column(nullable = false, length = 40)
    private String productCode;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private long amountFen;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(nullable = false, length = 30)
    private String channel;

    @Column(nullable = false, unique = true, length = 128)
    private String idempotencyKey;

    @Column(nullable = false, length = 64)
    private String requestFingerprint;

    @Column(nullable = false)
    private long refundedAmountFen;

    @Version
    private long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Payment() {
    }

    public Payment(String orderNo, String merchantOrderNo, String userId, String productCode,
                   int quantity, long amountFen, String channel, String idempotencyKey,
                   String requestFingerprint) {
        this.orderNo = orderNo;
        this.merchantOrderNo = merchantOrderNo;
        this.userId = userId;
        this.productCode = productCode;
        this.quantity = quantity;
        this.amountFen = amountFen;
        this.currency = "CNY";
        this.status = PaymentStatus.CREATED;
        this.channel = channel;
        this.idempotencyKey = idempotencyKey;
        this.requestFingerprint = requestFingerprint;
        this.refundedAmountFen = 0;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public String getOrderNo() { return orderNo; }
    public String getMerchantOrderNo() { return merchantOrderNo; }
    public String getUserId() { return userId; }
    public String getProductCode() { return productCode; }
    public int getQuantity() { return quantity; }
    public long getAmountFen() { return amountFen; }
    public String getCurrency() { return currency; }
    public PaymentStatus getStatus() { return status; }
    public String getChannel() { return channel; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getRequestFingerprint() { return requestFingerprint; }
    public long getRefundedAmountFen() { return refundedAmountFen; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setStatus(PaymentStatus status) { this.status = status; }
    public void setRefundedAmountFen(long refundedAmountFen) { this.refundedAmountFen = refundedAmountFen; }
}
