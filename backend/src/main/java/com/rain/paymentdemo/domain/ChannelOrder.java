/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "channel_orders")
public class ChannelOrder {

    @Id
    @Column(length = 40)
    private String orderNo;

    @Column(nullable = false, unique = true, length = 40)
    private String channelTradeNo;

    @Column(nullable = false)
    private long amountFen;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ChannelState state;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ChannelOrder() {
    }

    public ChannelOrder(String orderNo, String channelTradeNo, long amountFen) {
        this.orderNo = orderNo;
        this.channelTradeNo = channelTradeNo;
        this.amountFen = amountFen;
        this.state = ChannelState.NOT_STARTED;
        this.updatedAt = Instant.now();
    }

    public String getOrderNo() { return orderNo; }
    public String getChannelTradeNo() { return channelTradeNo; }
    public long getAmountFen() { return amountFen; }
    public ChannelState getState() { return state; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setState(ChannelState state) {
        this.state = state;
        this.updatedAt = Instant.now();
    }
}
