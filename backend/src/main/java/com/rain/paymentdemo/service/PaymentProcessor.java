/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.AccountBalance;
import com.rain.paymentdemo.domain.ChannelCatalog;
import com.rain.paymentdemo.domain.ChannelKind;
import com.rain.paymentdemo.domain.ChannelState;
import com.rain.paymentdemo.domain.Direction;
import com.rain.paymentdemo.domain.LedgerEntry;
import com.rain.paymentdemo.domain.OutboxEvent;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.repository.AccountBalanceRepository;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.LedgerEntryRepository;
import com.rain.paymentdemo.repository.OutboxEventRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

@Service
public class PaymentProcessor {

    private static final Logger log = LoggerFactory.getLogger(PaymentProcessor.class);

    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final AccountBalanceRepository accountBalanceRepository;
    private final EventPayloads eventPayloads;

    public PaymentProcessor(PaymentRepository paymentRepository,
                            ChannelOrderRepository channelOrderRepository,
                            LedgerEntryRepository ledgerEntryRepository,
                            OutboxEventRepository outboxEventRepository,
                            AccountBalanceRepository accountBalanceRepository,
                            EventPayloads eventPayloads) {
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.eventPayloads = eventPayloads;
    }

    @Transactional
    public Payment succeed(String orderNo) {
        Payment payment = required(orderNo);
        channelOrderRepository.compareAndSet(orderNo,
                EnumSet.of(ChannelState.NOT_STARTED, ChannelState.PAYING, ChannelState.FAILED, ChannelState.CLOSED),
                ChannelState.SUCCESS, Instant.now());
        if (payment.getStatus().isPaid()) {
            return payment;
        }
        if (payment.getStatus() == PaymentStatus.CLOSED || payment.getStatus() == PaymentStatus.FAILED) {
            log.warn("Late successful channel result for terminal order {}; local status remains {}",
                    orderNo, payment.getStatus());
            return payment;
        }
        if (!payment.getStatus().canTransitTo(PaymentStatus.SUCCESS)) {
            throw BusinessException.conflict("INVALID_PAYMENT_STATE", "当前状态不能确认支付成功: " + payment.getStatus());
        }

        int changed = paymentRepository.compareAndSet(orderNo, payment.getStatus(), PaymentStatus.SUCCESS,
                payment.getVersion(), Instant.now());
        if (changed == 0) {
            Payment current = required(orderNo);
            if (current.getStatus().isPaid()) {
                return current;
            }
            throw BusinessException.conflict("CONCURRENT_STATE_CHANGE", "订单状态已变化，请重试或主动查单");
        }

        Payment succeeded = required(orderNo);
        if (ChannelCatalog.find(payment.getChannel()).kind() == ChannelKind.BALANCE) {
            debitBalance(succeeded);
        }

        ledgerEntryRepository.saveAll(List.of(
                new LedgerEntry(OrderNumbers.ledger(), orderNo, orderNo, "CHANNEL_CLEARING",
                        Direction.DEBIT, succeeded.getAmountFen()),
                new LedgerEntry(OrderNumbers.ledger(), orderNo, orderNo, "MERCHANT:" + succeeded.getUserId(),
                        Direction.CREDIT, succeeded.getAmountFen())
        ));
        outboxEventRepository.save(new OutboxEvent(orderNo, "PAYMENT_SUCCEEDED", eventPayloads.payment(succeeded)));
        return succeeded;
    }

    @Transactional
    public Payment fail(String orderNo) {
        Payment payment = required(orderNo);
        if (payment.getStatus().isPaid() || payment.getStatus() == PaymentStatus.CLOSED
                || payment.getStatus() == PaymentStatus.FAILED) {
            return payment;
        }
        if (!payment.getStatus().canTransitTo(PaymentStatus.FAILED)) {
            throw BusinessException.conflict("INVALID_PAYMENT_STATE", "当前状态不能确认支付失败: " + payment.getStatus());
        }
        int changed = paymentRepository.compareAndSet(orderNo, payment.getStatus(), PaymentStatus.FAILED,
                payment.getVersion(), Instant.now());
        if (changed == 0) {
            return required(orderNo);
        }
        Payment failed = required(orderNo);
        channelOrderRepository.compareAndSet(orderNo, EnumSet.of(ChannelState.PAYING),
                ChannelState.FAILED, Instant.now());
        outboxEventRepository.save(new OutboxEvent(orderNo, "PAYMENT_FAILED", eventPayloads.payment(failed)));
        return failed;
    }

    private void debitBalance(Payment payment) {
        int updated = accountBalanceRepository.debitIfSufficient(payment.getUserId(), payment.getAmountFen());
        if (updated == 0) {
            AccountBalance balance = accountBalanceRepository.findById(payment.getUserId()).orElse(null);
            String detail = balance == null ? "余额账户不存在: " + payment.getUserId() : "用户余额不足";
            throw BusinessException.conflict("INSUFFICIENT_BALANCE", detail);
        }
    }

    private Payment required(String orderNo) {
        return paymentRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("支付订单不存在: " + orderNo));
    }
}
