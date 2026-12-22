/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.repository;

import com.rain.paymentdemo.domain.AccountBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountBalanceRepository extends JpaRepository<AccountBalance, String> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update AccountBalance b set b.balanceFen = b.balanceFen - :amount " +
            "where b.userId = :userId and b.balanceFen >= :amount")
    int debitIfSufficient(@Param("userId") String userId, @Param("amount") long amount);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update AccountBalance b set b.balanceFen = b.balanceFen + :amount where b.userId = :userId")
    int credit(@Param("userId") String userId, @Param("amount") long amount);
}
