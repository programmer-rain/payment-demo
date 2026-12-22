/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelOrder;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentCallback;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.PaymentCallbackRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class CallbackService {

    private final HmacCallbackSigner signer;
    private final ObjectMapper objectMapper;
    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;
    private final PaymentCallbackRepository callbackRepository;
    private final CallbackWriter callbackWriter;
    private final PaymentProcessor paymentProcessor;

    public CallbackService(HmacCallbackSigner signer, ObjectMapper objectMapper,
                           PaymentRepository paymentRepository, ChannelOrderRepository channelOrderRepository,
                           PaymentCallbackRepository callbackRepository, CallbackWriter callbackWriter,
                           PaymentProcessor paymentProcessor) {
        this.signer = signer;
        this.objectMapper = objectMapper;
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
        this.callbackRepository = callbackRepository;
        this.callbackWriter = callbackWriter;
        this.paymentProcessor = paymentProcessor;
    }

    public PaymentView handle(SignedCallback callback) {
        signer.verify(callback.rawBody(), callback.timestamp(), callback.nonce(), callback.signature());
        CallbackPayload payload = parse(callback.rawBody());
        validateAgainstLocalOrder(payload);
        String payloadHash = Digests.sha256(callback.rawBody());

        PaymentCallback recorded = callbackRepository.findById(callback.nonce()).orElse(null);
        if (recorded != null) {
            verifySamePayload(recorded, payloadHash);
        } else {
            try {
                callbackWriter.record(callback.nonce(), payload.orderNo(), payload.result(), payloadHash);
            } catch (DataIntegrityViolationException e) {
                PaymentCallback concurrent = callbackRepository.findById(callback.nonce())
                        .orElseThrow(() -> BusinessException.conflict("CALLBACK_REPLAY_CONFLICT", "回调 nonce 冲突"));
                verifySamePayload(concurrent, payloadHash);
            }
        }

        Payment result = "SUCCESS".equals(payload.result())
                ? paymentProcessor.succeed(payload.orderNo())
                : paymentProcessor.fail(payload.orderNo());
        return PaymentView.from(result);
    }

    private CallbackPayload parse(String rawBody) {
        final CallbackPayload payload;
        try {
            payload = objectMapper.readValue(rawBody, CallbackPayload.class);
        } catch (JsonProcessingException e) {
            throw BusinessException.badRequest("INVALID_CALLBACK_JSON", "回调 JSON 格式或字段类型非法");
        }
        if (payload.orderNo() == null || payload.orderNo().isBlank()
                || payload.channelTradeNo() == null || payload.channelTradeNo().isBlank()
                || payload.amountFen() == null || payload.amountFen().isBlank()
                || !("SUCCESS".equals(payload.result()) || "FAILED".equals(payload.result()))) {
            throw BusinessException.badRequest("INVALID_CALLBACK_PAYLOAD", "回调缺少必要字段或 result 非法");
        }
        return payload;
    }

    private void validateAgainstLocalOrder(CallbackPayload payload) {
        Payment payment = paymentRepository.findById(payload.orderNo())
                .orElseThrow(() -> BusinessException.notFound("回调对应订单不存在: " + payload.orderNo()));
        ChannelOrder channelOrder = channelOrderRepository.findById(payload.orderNo())
                .orElseThrow(() -> BusinessException.notFound("回调对应渠道单不存在: " + payload.orderNo()));
        final long callbackAmount;
        try {
            callbackAmount = Long.parseLong(payload.amountFen());
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("INVALID_CALLBACK_AMOUNT", "回调金额必须为整数字符串");
        }
        if (!channelOrder.getChannelTradeNo().equals(payload.channelTradeNo())) {
            throw BusinessException.conflict("CHANNEL_TRADE_MISMATCH", "渠道交易号与本地订单不匹配");
        }
        if (callbackAmount != payment.getAmountFen() || callbackAmount != channelOrder.getAmountFen()) {
            throw BusinessException.conflict("CALLBACK_AMOUNT_MISMATCH", "回调金额与本地服务端订单金额不一致");
        }
    }

    private void verifySamePayload(PaymentCallback recorded, String payloadHash) {
        if (!recorded.getPayloadHash().equals(payloadHash)) {
            throw BusinessException.conflict("NONCE_REUSED", "相同 nonce 不能携带不同回调内容");
        }
    }
}
