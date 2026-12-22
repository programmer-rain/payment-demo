/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelOrder;
import com.rain.paymentdemo.domain.ChannelState;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;

@Service
public class PaymentCloseService {

    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;
    private final PaymentQueryService queryService;
    private final PaymentProcessor paymentProcessor;

    public PaymentCloseService(PaymentRepository paymentRepository,
                               ChannelOrderRepository channelOrderRepository,
                               PaymentQueryService queryService,
                               PaymentProcessor paymentProcessor) {
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
        this.queryService = queryService;
        this.paymentProcessor = paymentProcessor;
    }

    @Transactional
    public PaymentView close(String orderNo) {
        queryService.query(orderNo);
        Payment payment = requiredPayment(orderNo);
        if (payment.getStatus().isPaid()) {
            return PaymentView.from(payment);
        }
        if (payment.getStatus() == PaymentStatus.CLOSED) {
            return PaymentView.from(payment);
        }

        int channelClosed = channelOrderRepository.compareAndSet(orderNo,
                EnumSet.of(ChannelState.NOT_STARTED, ChannelState.PAYING, ChannelState.FAILED),
                ChannelState.CLOSED, Instant.now());
        ChannelOrder channel = channelOrderRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("渠道订单不存在: " + orderNo));
        if (channelClosed == 0 && channel.getState() == ChannelState.SUCCESS) {
            Payment result = paymentProcessor.succeed(orderNo);
            if (!result.getStatus().isPaid()) {
                throw BusinessException.conflict("LATE_SUCCESS_ON_TERMINAL_ORDER",
                        "渠道已成功但本地终态未覆盖；差异已保留供对账处理: " + orderNo);
            }
            return PaymentView.from(result);
        }
        if (channel.getState() != ChannelState.CLOSED) {
            throw BusinessException.conflict("CHANNEL_CLOSE_REJECTED", "渠道当前状态不允许关单: " + channel.getState());
        }

        if (payment.getStatus() != PaymentStatus.CREATED && payment.getStatus() != PaymentStatus.PAYING
                && payment.getStatus() != PaymentStatus.PROCESSING && payment.getStatus() != PaymentStatus.FAILED) {
            throw BusinessException.conflict("INVALID_PAYMENT_STATE", "当前状态不能关单: " + payment.getStatus());
        }
        int changed = paymentRepository.compareAndSet(orderNo, payment.getStatus(), PaymentStatus.CLOSED,
                payment.getVersion(), Instant.now());
        if (changed == 0) {
            throw BusinessException.conflict("CONCURRENT_STATE_CHANGE", "订单状态已变化，请重试");
        }
        return PaymentView.from(requiredPayment(orderNo));
    }

    private Payment requiredPayment(String orderNo) {
        return paymentRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("支付订单不存在: " + orderNo));
    }
}
