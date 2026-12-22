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
@Table(name = "ledger_entries",
        uniqueConstraints = @UniqueConstraint(name = "uk_ledger_reference", columnNames = {"referenceNo", "accountId", "direction"}),
        indexes = @Index(name = "idx_ledger_order", columnList = "orderNo"))
public class LedgerEntry {

    @Id
    @Column(length = 40)
    private String entryNo;

    @Column(nullable = false, length = 40)
    private String orderNo;

    @Column(nullable = false, length = 40)
    private String referenceNo;

    @Column(nullable = false, length = 100)
    private String accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Direction direction;

    @Column(nullable = false)
    private long amountFen;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected LedgerEntry() {
    }

    public LedgerEntry(String entryNo, String orderNo, String referenceNo, String accountId,
                       Direction direction, long amountFen) {
        this.entryNo = entryNo;
        this.orderNo = orderNo;
        this.referenceNo = referenceNo;
        this.accountId = accountId;
        this.direction = direction;
        this.amountFen = amountFen;
        this.createdAt = Instant.now();
    }

    public String getEntryNo() { return entryNo; }
    public String getOrderNo() { return orderNo; }
    public String getReferenceNo() { return referenceNo; }
    public String getAccountId() { return accountId; }
    public Direction getDirection() { return direction; }
    public long getAmountFen() { return amountFen; }
    public Instant getCreatedAt() { return createdAt; }
}
