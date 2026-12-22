/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.Refund;
import com.rain.paymentdemo.repository.RefundRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefundCreationWriter {

    private final RefundRepository refundRepository;

    public RefundCreationWriter(RefundRepository refundRepository) {
        this.refundRepository = refundRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Refund create(String orderNo, String idempotencyKey, String fingerprint, long amountFen) {
        return refundRepository.save(new Refund(OrderNumbers.refund(), orderNo, idempotencyKey, fingerprint, amountFen));
    }
}
