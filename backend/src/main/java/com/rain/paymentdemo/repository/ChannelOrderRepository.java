/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.repository;

import com.rain.paymentdemo.domain.ChannelOrder;
import com.rain.paymentdemo.domain.ChannelState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;

public interface ChannelOrderRepository extends JpaRepository<ChannelOrder, String> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update ChannelOrder c set c.state = :to, c.updatedAt = :now " +
            "where c.orderNo = :orderNo and c.state in :from")
    int compareAndSet(@Param("orderNo") String orderNo,
                      @Param("from") Collection<ChannelState> from,
                      @Param("to") ChannelState to,
                      @Param("now") Instant now);
}
