/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.repository;

import com.rain.paymentdemo.domain.OutboxEvent;
import com.rain.paymentdemo.domain.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findTop100ByStatusOrderByIdAsc(OutboxStatus status);
    List<OutboxEvent> findByOrderNoOrderByIdAsc(String orderNo);
    long countByOrderNo(String orderNo);
}
