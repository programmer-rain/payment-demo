/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.domain.Refund;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.repository.RefundRepository;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import com.rain.paymentdemo.web.PaymentContracts.RefundRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class RefundService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final RefundCreationWriter creationWriter;
    private final RefundProcessor refundProcessor;

    public RefundService(PaymentRepository paymentRepository,
                         RefundRepository refundRepository,
                         RefundCreationWriter creationWriter,
                         RefundProcessor refundProcessor) {
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.creationWriter = creationWriter;
        this.refundProcessor = refundProcessor;
    }

    public PaymentView refund(String orderNo, RefundRequest request, String idempotencyKey) {
        String key = PaymentService.requireIdempotencyKey(idempotencyKey);
        long amountFen = parsePositiveAmount(request.amountFen());
        String fingerprint = Digests.sha256(Long.toString(amountFen));

        Refund existing = refundRepository.findByOrderNoAndIdempotencyKey(orderNo, key).orElse(null);
        if (existing != null) {
            return resumeExisting(existing, fingerprint);
        }

        Payment payment = paymentRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("支付订单不存在: " + orderNo));
        if (payment.getStatus() != PaymentStatus.SUCCESS && payment.getStatus() != PaymentStatus.REFUNDING) {
            throw BusinessException.conflict("PAYMENT_NOT_REFUNDABLE", "只有支付成功订单可退款");
        }
        if (amountFen > payment.getAmountFen() - payment.getRefundedAmountFen()) {
            throw BusinessException.conflict("REFUND_AMOUNT_EXCEEDED", "累计退款金额不能超过原支付金额");
        }

        Refund refund;
        try {
            refund = creationWriter.create(orderNo, key, fingerprint, amountFen);
        } catch (DataIntegrityViolationException e) {
            Refund concurrent = refundRepository.findByOrderNoAndIdempotencyKey(orderNo, key)
                    .orElseThrow(() -> BusinessException.conflict("REFUND_CREATE_CONFLICT", "退款并发创建冲突，请重试"));
            return resumeExisting(concurrent, fingerprint);
        }
        return PaymentView.from(refundProcessor.process(refund.getRefundNo()));
    }

    private PaymentView resumeExisting(Refund existing, String fingerprint) {
        if (!existing.getRequestFingerprint().equals(fingerprint)) {
            throw BusinessException.conflict("REFUND_IDEMPOTENCY_KEY_REUSED", "相同幂等键不能修改退款金额");
        }
        return PaymentView.from(refundProcessor.process(existing.getRefundNo()));
    }

    private long parsePositiveAmount(String value) {
        final long amount;
        try {
            amount = Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("INVALID_REFUND_AMOUNT", "退款金额必须为 Long 范围内的正整数分");
        }
        if (amount <= 0) {
            throw BusinessException.badRequest("INVALID_REFUND_AMOUNT", "退款金额必须大于 0 分");
        }
        return amount;
    }
}
