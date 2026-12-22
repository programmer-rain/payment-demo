/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.domain;

public enum PaymentStatus {
    CREATED,
    PAYING,
    PROCESSING,
    SUCCESS,
    FAILED,
    CLOSED,
    REFUNDING,
    REFUNDED;

    public boolean isPaid() {
        return this == SUCCESS || this == REFUNDING || this == REFUNDED;
    }

    public boolean canTransitTo(PaymentStatus target) {
        if (this == target) {
            return true;
        }
        return switch (this) {
            case CREATED -> target == PAYING || target == PROCESSING || target == SUCCESS
                    || target == FAILED || target == CLOSED;
            case PAYING -> target == PROCESSING || target == SUCCESS || target == FAILED || target == CLOSED;
            case PROCESSING -> target == PAYING || target == SUCCESS || target == FAILED || target == CLOSED;
            case SUCCESS -> target == REFUNDING || target == REFUNDED;
            case REFUNDING -> target == SUCCESS || target == REFUNDED;
            case FAILED, CLOSED, REFUNDED -> false;
        };
    }
}
