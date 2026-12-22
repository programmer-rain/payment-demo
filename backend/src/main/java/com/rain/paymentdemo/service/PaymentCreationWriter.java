/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelCatalog.ChannelDefinition;
import com.rain.paymentdemo.domain.ChannelOrder;
import com.rain.paymentdemo.domain.OutboxEvent;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.ProductCatalog.Product;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.OutboxEventRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.web.PaymentContracts.CreatePaymentRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentCreationWriter {

    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final EventPayloads eventPayloads;

    public PaymentCreationWriter(PaymentRepository paymentRepository,
                                 ChannelOrderRepository channelOrderRepository,
                                 OutboxEventRepository outboxEventRepository,
                                 EventPayloads eventPayloads) {
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.eventPayloads = eventPayloads;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Payment create(CreatePaymentRequest request, String idempotencyKey, String fingerprint,
                          Product product, ChannelDefinition channel, long amountFen) {
        Payment payment = new Payment(
                OrderNumbers.payment(), request.merchantOrderNo(), request.userId(),
                product.code(), request.quantity(), amountFen, channel.code(),
                idempotencyKey, fingerprint
        );
        payment = paymentRepository.saveAndFlush(payment);
        channelOrderRepository.save(new ChannelOrder(payment.getOrderNo(), OrderNumbers.channel(), amountFen));
        outboxEventRepository.save(new OutboxEvent(payment.getOrderNo(), "PAYMENT_CREATED", eventPayloads.payment(payment)));
        return payment;
    }
}
