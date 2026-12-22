/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.OutboxEvent;
import com.rain.paymentdemo.domain.OutboxStatus;
import com.rain.paymentdemo.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "payment.scheduling", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventRepository outboxEventRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final OutboxStateWriter stateWriter;

    public OutboxRelay(OutboxEventRepository outboxEventRepository,
                       ApplicationEventPublisher eventPublisher,
                       OutboxStateWriter stateWriter) {
        this.outboxEventRepository = outboxEventRepository;
        this.eventPublisher = eventPublisher;
        this.stateWriter = stateWriter;
    }

    @Scheduled(fixedDelayString = "${payment.scheduling.outbox-fixed-delay-ms:1000}")
    public void relayPending() {
        List<OutboxEvent> pending = outboxEventRepository.findTop100ByStatusOrderByIdAsc(OutboxStatus.PENDING);
        for (OutboxEvent event : pending) {
            try {
                eventPublisher.publishEvent(new OutboxMessage(event.getId(), event.getEventType(),
                        event.getOrderNo(), event.getPayload()));
                stateWriter.markSent(event.getId());
            } catch (Exception e) {
                stateWriter.recordFailure(event.getId());
                log.warn("Outbox delivery failed; eventId={}, retry scheduled", event.getId());
            }
        }
    }
}
