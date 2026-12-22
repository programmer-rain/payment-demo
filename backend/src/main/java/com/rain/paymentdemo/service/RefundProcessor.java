/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelCatalog;
import com.rain.paymentdemo.domain.ChannelKind;
import com.rain.paymentdemo.domain.Direction;
import com.rain.paymentdemo.domain.LedgerEntry;
import com.rain.paymentdemo.domain.OutboxEvent;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.domain.Refund;
import com.rain.paymentdemo.domain.RefundStatus;
import com.rain.paymentdemo.repository.AccountBalanceRepository;
import com.rain.paymentdemo.repository.LedgerEntryRepository;
import com.rain.paymentdemo.repository.OutboxEventRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.repository.RefundRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RefundProcessor {

    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final AccountBalanceRepository accountBalanceRepository;
    private final EventPayloads eventPayloads;

    public RefundProcessor(RefundRepository refundRepository,
                           PaymentRepository paymentRepository,
                           LedgerEntryRepository ledgerEntryRepository,
                           OutboxEventRepository outboxEventRepository,
                           AccountBalanceRepository accountBalanceRepository,
                           EventPayloads eventPayloads) {
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.eventPayloads = eventPayloads;
    }

    @Transactional
    public Payment process(String refundNo) {
        Refund refund = refundRepository.findById(refundNo)
                .orElseThrow(() -> BusinessException.notFound("退款单不存在: " + refundNo));
        Payment payment = paymentRepository.findForUpdate(refund.getOrderNo())
                .orElseThrow(() -> BusinessException.notFound("支付订单不存在: " + refund.getOrderNo()));
        if (refund.getStatus() == RefundStatus.REFUNDED) {
            return payment;
        }
        if (payment.getStatus() != PaymentStatus.SUCCESS && payment.getStatus() != PaymentStatus.REFUNDING) {
            throw BusinessException.conflict("PAYMENT_NOT_REFUNDABLE", "只有成功或部分退款订单可退款");
        }
        if (refund.getAmountFen() > payment.getAmountFen() - payment.getRefundedAmountFen()) {
            throw BusinessException.conflict("REFUND_AMOUNT_EXCEEDED", "累计退款金额不能超过原支付金额");
        }

        payment.setStatus(PaymentStatus.REFUNDING);
        paymentRepository.saveAndFlush(payment);
        payment.setRefundedAmountFen(payment.getRefundedAmountFen() + refund.getAmountFen());
        payment.setStatus(payment.getRefundedAmountFen() == payment.getAmountFen()
                ? PaymentStatus.REFUNDED : PaymentStatus.SUCCESS);
        refund.markRefunded();

        if (ChannelCatalog.find(payment.getChannel()).kind() == ChannelKind.BALANCE) {
            accountBalanceRepository.credit(payment.getUserId(), refund.getAmountFen());
        }
        ledgerEntryRepository.saveAll(List.of(
                new LedgerEntry(OrderNumbers.ledger(), payment.getOrderNo(), refund.getRefundNo(),
                        "CHANNEL_CLEARING", Direction.CREDIT, refund.getAmountFen()),
                new LedgerEntry(OrderNumbers.ledger(), payment.getOrderNo(), refund.getRefundNo(),
                        "MERCHANT:" + payment.getUserId(), Direction.DEBIT, refund.getAmountFen())
        ));
        outboxEventRepository.save(new OutboxEvent(payment.getOrderNo(), "PAYMENT_REFUNDED",
                eventPayloads.refund(payment, refund)));
        return payment;
    }
}
