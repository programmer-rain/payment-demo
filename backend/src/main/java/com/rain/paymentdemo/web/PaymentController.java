/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.web;

import com.rain.paymentdemo.service.PaymentCloseService;
import com.rain.paymentdemo.service.PaymentDetailsService;
import com.rain.paymentdemo.service.PaymentQueryService;
import com.rain.paymentdemo.service.PaymentService;
import com.rain.paymentdemo.service.RefundService;
import com.rain.paymentdemo.web.PaymentContracts.CreatePaymentRequest;
import com.rain.paymentdemo.web.PaymentContracts.PaymentDetailsView;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import com.rain.paymentdemo.web.PaymentContracts.RefundRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentDetailsService detailsService;
    private final PaymentQueryService queryService;
    private final PaymentCloseService closeService;
    private final RefundService refundService;

    public PaymentController(PaymentService paymentService, PaymentDetailsService detailsService,
                             PaymentQueryService queryService, PaymentCloseService closeService,
                             RefundService refundService) {
        this.paymentService = paymentService;
        this.detailsService = detailsService;
        this.queryService = queryService;
        this.closeService = closeService;
        this.refundService = refundService;
    }

    @PostMapping
    public PaymentView create(@Valid @RequestBody CreatePaymentRequest request,
                              @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return paymentService.create(request, idempotencyKey);
    }

    @GetMapping("/{orderNo}")
    public PaymentView get(@PathVariable String orderNo) {
        return paymentService.get(orderNo);
    }

    @GetMapping("/{orderNo}/details")
    public PaymentDetailsView details(@PathVariable String orderNo) {
        return detailsService.details(orderNo);
    }

    @PostMapping("/{orderNo}/prepay")
    public PaymentView prepay(@PathVariable String orderNo) {
        return paymentService.prepay(orderNo);
    }

    @PostMapping("/{orderNo}/query")
    public PaymentView query(@PathVariable String orderNo) {
        return queryService.query(orderNo);
    }

    @PostMapping("/{orderNo}/close")
    public PaymentView close(@PathVariable String orderNo) {
        return closeService.close(orderNo);
    }

    @PostMapping("/{orderNo}/refunds")
    public PaymentView refund(@PathVariable String orderNo, @Valid @RequestBody RefundRequest request,
                              @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return refundService.refund(orderNo, request, idempotencyKey);
    }
}
