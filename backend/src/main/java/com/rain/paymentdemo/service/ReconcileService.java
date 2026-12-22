/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelOrder;
import com.rain.paymentdemo.domain.ChannelState;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.web.PaymentContracts.ReconcileView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReconcileService {

    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;

    public ReconcileService(PaymentRepository paymentRepository, ChannelOrderRepository channelOrderRepository) {
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
    }

    @Transactional(readOnly = true)
    public ReconcileView reconcile() {
        List<Payment> payments = paymentRepository.findAll();
        List<ChannelOrder> channelOrders = channelOrderRepository.findAll();
        Map<String, Payment> paymentByOrder = payments.stream()
                .collect(Collectors.toMap(Payment::getOrderNo, Function.identity()));
        Map<String, ChannelOrder> channelByOrder = channelOrders.stream()
                .collect(Collectors.toMap(ChannelOrder::getOrderNo, Function.identity()));

        List<String> onlyInChannel = new ArrayList<>();
        List<String> onlyInLocal = new ArrayList<>();
        List<String> amountDiff = new ArrayList<>();

        for (ChannelOrder channel : channelOrders) {
            Payment payment = paymentByOrder.get(channel.getOrderNo());
            if (channel.getState() == ChannelState.SUCCESS && (payment == null || !payment.getStatus().isPaid())) {
                onlyInChannel.add(channel.getOrderNo());
            }
            if (payment != null && channel.getAmountFen() != payment.getAmountFen()) {
                amountDiff.add(channel.getOrderNo() + ":channel=" + channel.getAmountFen()
                        + ",local=" + payment.getAmountFen());
            }
        }
        for (Payment payment : payments) {
            ChannelOrder channel = channelByOrder.get(payment.getOrderNo());
            if (payment.getStatus().isPaid() && (channel == null || channel.getState() != ChannelState.SUCCESS)) {
                onlyInLocal.add(payment.getOrderNo());
            }
        }
        return new ReconcileView(onlyInChannel, onlyInLocal, amountDiff);
    }
}
