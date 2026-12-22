/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelOrder;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.LedgerEntryRepository;
import com.rain.paymentdemo.repository.NotificationRepository;
import com.rain.paymentdemo.repository.OutboxEventRepository;
import com.rain.paymentdemo.repository.PaymentCallbackRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.repository.RefundRepository;
import com.rain.paymentdemo.web.PaymentContracts.CallbackView;
import com.rain.paymentdemo.web.PaymentContracts.LedgerEntryView;
import com.rain.paymentdemo.web.PaymentContracts.NotificationView;
import com.rain.paymentdemo.web.PaymentContracts.OutboxEventView;
import com.rain.paymentdemo.web.PaymentContracts.PaymentDetailsView;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import com.rain.paymentdemo.web.PaymentContracts.RefundView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentDetailsService {

    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final PaymentCallbackRepository callbackRepository;
    private final NotificationRepository notificationRepository;
    private final RefundRepository refundRepository;

    public PaymentDetailsService(PaymentRepository paymentRepository,
                                 ChannelOrderRepository channelOrderRepository,
                                 LedgerEntryRepository ledgerEntryRepository,
                                 OutboxEventRepository outboxEventRepository,
                                 PaymentCallbackRepository callbackRepository,
                                 NotificationRepository notificationRepository,
                                 RefundRepository refundRepository) {
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.callbackRepository = callbackRepository;
        this.notificationRepository = notificationRepository;
        this.refundRepository = refundRepository;
    }

    @Transactional(readOnly = true)
    public PaymentDetailsView details(String orderNo) {
        PaymentView payment = paymentRepository.findById(orderNo)
                .map(PaymentView::from)
                .orElseThrow(() -> BusinessException.notFound("支付订单不存在: " + orderNo));
        ChannelOrder channel = channelOrderRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("渠道订单不存在: " + orderNo));
        return new PaymentDetailsView(
                payment,
                ledgerEntryRepository.findByOrderNoOrderByCreatedAtAsc(orderNo).stream().map(LedgerEntryView::from).toList(),
                outboxEventRepository.findByOrderNoOrderByIdAsc(orderNo).stream().map(OutboxEventView::from).toList(),
                callbackRepository.findByOrderNoOrderByCreatedAtAsc(orderNo).stream().map(CallbackView::from).toList(),
                notificationRepository.findByOrderNoOrderByCreatedAtAsc(orderNo).stream().map(NotificationView::from).toList(),
                channel.getState(),
                refundRepository.findByOrderNoOrderByCreatedAtAsc(orderNo).stream().map(RefundView::from).toList()
        );
    }
}
