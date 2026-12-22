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
@Table(name = "notifications", indexes = @Index(name = "idx_notification_order", columnList = "orderNo"))
public class Notification {

    @Id
    private Long eventId;

    @Column(nullable = false, length = 50)
    private String eventType;

    @Column(nullable = false, length = 40)
    private String orderNo;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Notification() {
    }

    public Notification(Long eventId, String eventType, String orderNo) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.orderNo = orderNo;
        this.createdAt = Instant.now();
    }

    public Long getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public String getOrderNo() { return orderNo; }
    public Instant getCreatedAt() { return createdAt; }
}
