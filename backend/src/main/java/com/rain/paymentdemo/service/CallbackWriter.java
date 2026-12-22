/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.PaymentCallback;
import com.rain.paymentdemo.repository.PaymentCallbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CallbackWriter {

    private final PaymentCallbackRepository callbackRepository;

    public CallbackWriter(PaymentCallbackRepository callbackRepository) {
        this.callbackRepository = callbackRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PaymentCallback record(String nonce, String orderNo, String result, String payloadHash) {
        return callbackRepository.save(new PaymentCallback(nonce, orderNo, result, payloadHash));
    }
}
