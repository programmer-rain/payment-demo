/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.web;

import com.rain.paymentdemo.service.CallbackService;
import com.rain.paymentdemo.service.MockScenarioService;
import com.rain.paymentdemo.service.ReconcileService;
import com.rain.paymentdemo.service.SignedCallback;
import com.rain.paymentdemo.web.PaymentContracts.ExecuteRequest;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import com.rain.paymentdemo.web.PaymentContracts.ReconcileView;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/demo")
public class DemoController {

    private final MockScenarioService scenarioService;
    private final CallbackService callbackService;
    private final ReconcileService reconcileService;

    public DemoController(MockScenarioService scenarioService, CallbackService callbackService,
                          ReconcileService reconcileService) {
        this.scenarioService = scenarioService;
        this.callbackService = callbackService;
        this.reconcileService = reconcileService;
    }

    @PostMapping("/channels/{orderNo}/execute")
    public PaymentView execute(@PathVariable String orderNo, @Valid @RequestBody ExecuteRequest request) {
        return scenarioService.execute(orderNo, request.scenario());
    }

    @PostMapping("/channels/callbacks")
    public PaymentView callback(@RequestBody String rawBody,
                                @RequestHeader("X-Timestamp") String timestamp,
                                @RequestHeader("X-Nonce") String nonce,
                                @RequestHeader("X-Signature") String signature) {
        return callbackService.handle(new SignedCallback(rawBody, timestamp, nonce, signature));
    }

    @PostMapping("/reconcile")
    public ReconcileView reconcile() {
        return reconcileService.reconcile();
    }
}
