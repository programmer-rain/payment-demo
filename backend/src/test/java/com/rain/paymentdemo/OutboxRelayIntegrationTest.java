/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo;

import com.rain.paymentdemo.domain.OutboxStatus;
import com.rain.paymentdemo.repository.NotificationRepository;
import com.rain.paymentdemo.repository.OutboxEventRepository;
import com.rain.paymentdemo.service.OutboxRelay;
import com.rain.paymentdemo.service.PaymentService;
import com.rain.paymentdemo.web.PaymentContracts.CreatePaymentRequest;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "payment.scheduling.enabled=true",
        "payment.scheduling.outbox-fixed-delay-ms=600000",
        "payment.scheduling.auto-query-fixed-delay-ms=600000"
})
class OutboxRelayIntegrationTest {

    @Autowired PaymentService paymentService;
    @Autowired OutboxRelay outboxRelay;
    @Autowired OutboxEventRepository outboxEventRepository;
    @Autowired NotificationRepository notificationRepository;

    @Test
    void relayPublishesMarksSentAndConsumerDeduplicates() {
        PaymentView payment = paymentService.create(new CreatePaymentRequest(
                "RELAY-M-" + UUID.randomUUID(), "demo-user", "PAYMENT_BASICS", 1, "MOCK_WECHAT"),
                "RELAY-K-" + UUID.randomUUID());

        outboxRelay.relayPending();
        outboxRelay.relayPending();

        assertThat(outboxEventRepository.findByOrderNoOrderByIdAsc(payment.orderNo()))
                .hasSize(1)
                .allMatch(event -> event.getStatus() == OutboxStatus.SENT && event.getSentAt() != null);
        assertThat(notificationRepository.findByOrderNoOrderByCreatedAtAsc(payment.orderNo())).hasSize(1);
    }
}
