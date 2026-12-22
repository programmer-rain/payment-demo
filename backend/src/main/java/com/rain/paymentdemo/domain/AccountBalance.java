/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "account_balances")
public class AccountBalance {

    @Id
    @Column(length = 80)
    private String userId;

    @Column(nullable = false)
    private long balanceFen;

    protected AccountBalance() {
    }

    public AccountBalance(String userId, long balanceFen) {
        this.userId = userId;
        this.balanceFen = balanceFen;
    }

    public String getUserId() { return userId; }
    public long getBalanceFen() { return balanceFen; }
    public void setBalanceFen(long balanceFen) { this.balanceFen = balanceFen; }
}
