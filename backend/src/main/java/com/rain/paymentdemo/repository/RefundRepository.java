/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.repository;

import com.rain.paymentdemo.domain.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, String> {
    Optional<Refund> findByOrderNoAndIdempotencyKey(String orderNo, String idempotencyKey);
    List<Refund> findByOrderNoOrderByCreatedAtAsc(String orderNo);
    long countByOrderNo(String orderNo);
}
