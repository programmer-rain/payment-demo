/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.repository;

import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByMerchantOrderNo(String merchantOrderNo);

    List<Payment> findByStatusInAndUpdatedAtBefore(Collection<PaymentStatus> statuses, Instant updatedBefore);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.orderNo = :orderNo")
    Optional<Payment> findForUpdate(@Param("orderNo") String orderNo);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Payment p set p.status = :to, p.version = p.version + 1, p.updatedAt = :now " +
            "where p.orderNo = :orderNo and p.status = :from and p.version = :expectedVersion")
    int compareAndSet(@Param("orderNo") String orderNo,
                      @Param("from") PaymentStatus from,
                      @Param("to") PaymentStatus to,
                      @Param("expectedVersion") long expectedVersion,
                      @Param("now") Instant now);
}
