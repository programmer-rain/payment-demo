/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelCatalog;
import com.rain.paymentdemo.domain.ChannelKind;
import com.rain.paymentdemo.domain.ChannelOrder;
import com.rain.paymentdemo.domain.ChannelState;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import com.rain.paymentdemo.web.PaymentContracts.Scenario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;

@Service
public class MockScenarioService {

    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;
    private final HmacCallbackSigner signer;
    private final CallbackService callbackService;

    public MockScenarioService(PaymentRepository paymentRepository,
                               ChannelOrderRepository channelOrderRepository,
                               HmacCallbackSigner signer,
                               CallbackService callbackService) {
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
        this.signer = signer;
        this.callbackService = callbackService;
    }

    @Transactional
    public PaymentView execute(String orderNo, Scenario scenario) {
        Payment payment = requiredPayment(orderNo);
        if (ChannelCatalog.find(payment.getChannel()).kind() != ChannelKind.MOCK) {
            throw BusinessException.badRequest("NOT_A_MOCK_CHANNEL", "只有 MOCK 渠道支持场景执行器");
        }
        if (payment.getStatus() != PaymentStatus.PAYING && payment.getStatus() != PaymentStatus.PROCESSING) {
            throw BusinessException.conflict("INVALID_DEMO_STATE", "请先预支付，且订单当前必须为 PAYING 或 PROCESSING");
        }
        ChannelOrder channel = requiredChannel(orderNo);

        switch (scenario) {
            case SUCCESS -> {
                markChannelSuccess(channel);
                callbackService.handle(signed(channel, "SUCCESS"));
            }
            case FAILED -> {
                channelOrderRepository.compareAndSet(orderNo, EnumSet.of(ChannelState.PAYING),
                        ChannelState.FAILED, Instant.now());
                callbackService.handle(signed(channel, "FAILED"));
            }
            case CALLBACK_LOST -> markChannelSuccess(channel);
            case TIMEOUT -> {
                if (payment.getStatus() == PaymentStatus.PAYING) {
                    int changed = paymentRepository.compareAndSet(orderNo, PaymentStatus.PAYING,
                            PaymentStatus.PROCESSING, payment.getVersion(), Instant.now());
                    if (changed == 0) {
                        throw BusinessException.conflict("CONCURRENT_STATE_CHANGE", "订单状态已变化，请重试");
                    }
                }
                markChannelSuccess(requiredChannel(orderNo));
            }
            case DUPLICATE_CALLBACK -> {
                markChannelSuccess(channel);
                SignedCallback callback = signed(channel, "SUCCESS");
                callbackService.handle(callback);
                callbackService.handle(callback);
            }
            case OUT_OF_ORDER -> {
                markChannelSuccess(channel);
                callbackService.handle(signed(channel, "SUCCESS"));
                callbackService.handle(signed(channel, "FAILED"));
            }
        }
        return PaymentView.from(requiredPayment(orderNo));
    }

    private void markChannelSuccess(ChannelOrder channel) {
        int changed = channelOrderRepository.compareAndSet(channel.getOrderNo(), EnumSet.of(ChannelState.PAYING),
                ChannelState.SUCCESS, Instant.now());
        ChannelState current = requiredChannel(channel.getOrderNo()).getState();
        if (changed == 0 && current != ChannelState.SUCCESS) {
            throw BusinessException.conflict("INVALID_CHANNEL_STATE", "模拟渠道当前不能置为成功: " + current);
        }
    }

    private SignedCallback signed(ChannelOrder channel, String result) {
        return signer.sign(new CallbackPayload(channel.getOrderNo(), channel.getChannelTradeNo(),
                Long.toString(channel.getAmountFen()), result));
    }

    private Payment requiredPayment(String orderNo) {
        return paymentRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("支付订单不存在: " + orderNo));
    }

    private ChannelOrder requiredChannel(String orderNo) {
        return channelOrderRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("渠道订单不存在: " + orderNo));
    }
}
