/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelCatalog;
import com.rain.paymentdemo.domain.ChannelCatalog.ChannelDefinition;
import com.rain.paymentdemo.domain.ChannelKind;
import com.rain.paymentdemo.domain.ChannelState;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.domain.ProductCatalog;
import com.rain.paymentdemo.domain.ProductCatalog.Product;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.web.PaymentContracts.CreatePaymentRequest;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;
    private final PaymentCreationWriter creationWriter;
    private final PaymentProcessor paymentProcessor;

    public PaymentService(PaymentRepository paymentRepository,
                          ChannelOrderRepository channelOrderRepository,
                          PaymentCreationWriter creationWriter,
                          PaymentProcessor paymentProcessor) {
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
        this.creationWriter = creationWriter;
        this.paymentProcessor = paymentProcessor;
    }

    public PaymentView create(CreatePaymentRequest request, String idempotencyKey) {
        String key = requireIdempotencyKey(idempotencyKey);
        String fingerprint = fingerprint(request);
        Payment existing = paymentRepository.findByIdempotencyKey(key).orElse(null);
        if (existing != null) {
            return samePaymentOrConflict(existing, fingerprint);
        }

        Product product = ProductCatalog.find(request.productCode());
        if (product == null) {
            throw BusinessException.badRequest("UNKNOWN_PRODUCT", "商品不存在: " + request.productCode());
        }
        ChannelDefinition channel = ChannelCatalog.find(request.channel());
        if (channel == null || !channel.enabled()) {
            throw BusinessException.badRequest("CHANNEL_UNAVAILABLE", "支付渠道不可用: " + request.channel());
        }

        long amountFen;
        try {
            amountFen = Math.multiplyExact(product.priceFen(), request.quantity());
        } catch (ArithmeticException e) {
            throw BusinessException.badRequest("AMOUNT_OVERFLOW", "订单金额超出支持范围");
        }
        if (amountFen < channel.minFen() || amountFen > channel.maxFen()) {
            throw BusinessException.badRequest("CHANNEL_AMOUNT_LIMIT",
                    "订单金额必须在渠道限额 " + channel.minFen() + " 到 " + channel.maxFen() + " 分之间");
        }

        try {
            return PaymentView.from(creationWriter.create(request, key, fingerprint, product, channel, amountFen));
        } catch (DataIntegrityViolationException e) {
            Payment concurrent = paymentRepository.findByIdempotencyKey(key).orElse(null);
            if (concurrent != null) {
                return samePaymentOrConflict(concurrent, fingerprint);
            }
            if (paymentRepository.findByMerchantOrderNo(request.merchantOrderNo()).isPresent()) {
                throw BusinessException.conflict("MERCHANT_ORDER_EXISTS", "商户订单号已存在，请复用原幂等键");
            }
            throw BusinessException.conflict("PAYMENT_CREATE_CONFLICT", "订单发生并发唯一约束冲突，请重试");
        }
    }

    @Transactional(readOnly = true)
    public PaymentView get(String orderNo) {
        return PaymentView.from(required(orderNo));
    }

    @Transactional(readOnly = true)
    public Payment required(String orderNo) {
        return paymentRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("支付订单不存在: " + orderNo));
    }

    @Transactional
    public PaymentView prepay(String orderNo) {
        Payment payment = required(orderNo);
        if (payment.getStatus() == PaymentStatus.CREATED) {
            channelOrderRepository.compareAndSet(orderNo, EnumSet.of(ChannelState.NOT_STARTED),
                    ChannelState.PAYING, Instant.now());
            int changed = paymentRepository.compareAndSet(orderNo, PaymentStatus.CREATED,
                    PaymentStatus.PAYING, payment.getVersion(), Instant.now());
            if (changed == 0) {
                throw BusinessException.conflict("CONCURRENT_STATE_CHANGE", "订单状态已变化，请重试");
            }
            payment = required(orderNo);
        }

        if (payment.getStatus() == PaymentStatus.PAYING
                && ChannelCatalog.find(payment.getChannel()).kind() == ChannelKind.BALANCE) {
            payment = paymentProcessor.succeed(orderNo);
        } else if (payment.getStatus() != PaymentStatus.PAYING
                && payment.getStatus() != PaymentStatus.PROCESSING
                && !payment.getStatus().isPaid()) {
            throw BusinessException.conflict("INVALID_PAYMENT_STATE", "当前状态不能发起预支付: " + payment.getStatus());
        }
        return PaymentView.from(required(orderNo));
    }

    static String fingerprint(CreatePaymentRequest request) {
        String canonical = request.merchantOrderNo() + "\n" + request.userId() + "\n"
                + request.productCode() + "\n" + request.quantity() + "\n" + request.channel();
        return Digests.sha256(canonical);
    }

    static String requireIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw BusinessException.badRequest("IDEMPOTENCY_KEY_REQUIRED", "Idempotency-Key 请求头不能为空");
        }
        if (idempotencyKey.length() > 128) {
            throw BusinessException.badRequest("IDEMPOTENCY_KEY_TOO_LONG", "Idempotency-Key 最长 128 个字符");
        }
        return idempotencyKey.trim();
    }

    private PaymentView samePaymentOrConflict(Payment existing, String fingerprint) {
        if (!existing.getRequestFingerprint().equals(fingerprint)) {
            throw BusinessException.conflict("IDEMPOTENCY_KEY_REUSED",
                    "相同 Idempotency-Key 不能用于不同请求参数");
        }
        return PaymentView.from(existing);
    }
}
