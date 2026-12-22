/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.repository;

import com.rain.paymentdemo.domain.PaymentCallback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentCallbackRepository extends JpaRepository<PaymentCallback, String> {
    List<PaymentCallback> findByOrderNoOrderByCreatedAtAsc(String orderNo);
    long countByOrderNo(String orderNo);
}
