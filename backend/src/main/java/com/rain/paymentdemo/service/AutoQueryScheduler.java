/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.PaymentProperties;
import com.rain.paymentdemo.domain.ChannelCatalog;
import com.rain.paymentdemo.domain.ChannelKind;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "payment.scheduling", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AutoQueryScheduler {

    private static final Logger log = LoggerFactory.getLogger(AutoQueryScheduler.class);

    private final PaymentRepository paymentRepository;
    private final PaymentQueryService queryService;
    private final PaymentProperties properties;
    private final Clock clock;

    public AutoQueryScheduler(PaymentRepository paymentRepository, PaymentQueryService queryService,
                              PaymentProperties properties, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.queryService = queryService;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${payment.scheduling.auto-query-fixed-delay-ms:5000}")
    public void queryStalledPayments() {
        Instant threshold = Instant.now(clock).minusSeconds(properties.autoQueryAfterSeconds());
        List<Payment> stalled = paymentRepository.findByStatusInAndUpdatedAtBefore(
                EnumSet.of(PaymentStatus.PAYING, PaymentStatus.PROCESSING), threshold);
        for (Payment payment : stalled) {
            if (ChannelCatalog.find(payment.getChannel()).kind() != ChannelKind.MOCK) {
                continue;
            }
            try {
                queryService.query(payment.getOrderNo());
            } catch (Exception e) {
                log.warn("Automatic channel query failed; orderNo={}", payment.getOrderNo());
            }
        }
    }
}
