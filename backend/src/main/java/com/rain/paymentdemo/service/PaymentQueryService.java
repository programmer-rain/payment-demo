/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import com.rain.paymentdemo.domain.ChannelOrder;
import com.rain.paymentdemo.domain.ChannelState;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import org.springframework.stereotype.Service;

@Service
public class PaymentQueryService {

    private final PaymentRepository paymentRepository;
    private final ChannelOrderRepository channelOrderRepository;
    private final HmacCallbackSigner signer;
    private final CallbackService callbackService;

    public PaymentQueryService(PaymentRepository paymentRepository,
                               ChannelOrderRepository channelOrderRepository,
                               HmacCallbackSigner signer,
                               CallbackService callbackService) {
        this.paymentRepository = paymentRepository;
        this.channelOrderRepository = channelOrderRepository;
        this.signer = signer;
        this.callbackService = callbackService;
    }

    public PaymentView query(String orderNo) {
        Payment payment = paymentRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("支付订单不存在: " + orderNo));
        ChannelOrder channel = channelOrderRepository.findById(orderNo)
                .orElseThrow(() -> BusinessException.notFound("渠道订单不存在: " + orderNo));

        if (channel.getState() == ChannelState.SUCCESS && payment.getStatus().isPaid()) {
            return PaymentView.from(payment);
        }
        if (channel.getState() == ChannelState.SUCCESS || channel.getState() == ChannelState.FAILED) {
            String result = channel.getState() == ChannelState.SUCCESS ? "SUCCESS" : "FAILED";
            SignedCallback callback = signer.sign(new CallbackPayload(orderNo, channel.getChannelTradeNo(),
                    Long.toString(channel.getAmountFen()), result));
            return callbackService.handle(callback);
        }
        return PaymentView.from(payment);
    }
}
