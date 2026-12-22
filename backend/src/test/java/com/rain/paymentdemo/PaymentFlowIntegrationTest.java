/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo;

import com.rain.paymentdemo.domain.ChannelState;
import com.rain.paymentdemo.domain.OutboxEvent;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.repository.AccountBalanceRepository;
import com.rain.paymentdemo.repository.ChannelOrderRepository;
import com.rain.paymentdemo.repository.LedgerEntryRepository;
import com.rain.paymentdemo.repository.NotificationRepository;
import com.rain.paymentdemo.repository.OutboxEventRepository;
import com.rain.paymentdemo.repository.PaymentCallbackRepository;
import com.rain.paymentdemo.repository.PaymentRepository;
import com.rain.paymentdemo.repository.RefundRepository;
import com.rain.paymentdemo.service.BusinessException;
import com.rain.paymentdemo.service.HmacCallbackSigner;
import com.rain.paymentdemo.service.MockScenarioService;
import com.rain.paymentdemo.service.NotificationConsumer;
import com.rain.paymentdemo.service.OutboxMessage;
import com.rain.paymentdemo.service.PaymentCloseService;
import com.rain.paymentdemo.service.PaymentDetailsService;
import com.rain.paymentdemo.service.PaymentQueryService;
import com.rain.paymentdemo.service.PaymentService;
import com.rain.paymentdemo.service.ReconcileService;
import com.rain.paymentdemo.service.RefundService;
import com.rain.paymentdemo.service.SignedCallback;
import com.rain.paymentdemo.service.CallbackPayload;
import com.rain.paymentdemo.web.PaymentContracts.CreatePaymentRequest;
import com.rain.paymentdemo.web.PaymentContracts.PaymentView;
import com.rain.paymentdemo.web.PaymentContracts.RefundRequest;
import com.rain.paymentdemo.web.PaymentContracts.Scenario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "payment.scheduling.enabled=false")
class PaymentFlowIntegrationTest {

    @Autowired PaymentService paymentService;
    @Autowired MockScenarioService scenarioService;
    @Autowired PaymentQueryService queryService;
    @Autowired PaymentCloseService closeService;
    @Autowired RefundService refundService;
    @Autowired ReconcileService reconcileService;
    @Autowired PaymentDetailsService detailsService;
    @Autowired PaymentRepository paymentRepository;
    @Autowired ChannelOrderRepository channelOrderRepository;
    @Autowired LedgerEntryRepository ledgerEntryRepository;
    @Autowired OutboxEventRepository outboxEventRepository;
    @Autowired PaymentCallbackRepository callbackRepository;
    @Autowired RefundRepository refundRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired NotificationConsumer notificationConsumer;
    @Autowired AccountBalanceRepository balanceRepository;
    @Autowired HmacCallbackSigner signer;
    @Autowired com.rain.paymentdemo.service.CallbackService callbackService;

    @Test
    void sameKeyAndSameRequestReturnsOriginalAndPersistsOutboxAtomically() {
        CreatePaymentRequest request = request("MOCK_WECHAT");
        String key = key();

        PaymentView first = paymentService.create(request, key);
        PaymentView second = paymentService.create(request, key);

        assertThat(second.orderNo()).isEqualTo(first.orderNo());
        assertThat(second.amountFen()).isEqualTo("1990");
        assertThat(paymentRepository.findByMerchantOrderNo(request.merchantOrderNo())).isPresent();
        assertThat(outboxEventRepository.findByOrderNoOrderByIdAsc(first.orderNo()))
                .extracting(OutboxEvent::getEventType)
                .contains("PAYMENT_CREATED");
        assertThat(detailsService.details(first.orderNo()).outboxEvents()).isNotEmpty();
    }

    @Test
    void sameKeyWithChangedRequestIsRejectedWith409() {
        CreatePaymentRequest request = request("MOCK_WECHAT");
        String key = key();
        paymentService.create(request, key);
        CreatePaymentRequest changed = new CreatePaymentRequest(request.merchantOrderNo(), request.userId(),
                request.productCode(), 2, request.channel());

        assertThatThrownBy(() -> paymentService.create(changed, key))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.getCode()).isEqualTo("IDEMPOTENCY_KEY_REUSED");
                });
    }

    @Test
    void duplicateCallbackCreatesOnlyTwoLedgerEntriesAndOneNonceRecord() {
        PaymentView paying = paying("MOCK_WECHAT");

        PaymentView result = scenarioService.execute(paying.orderNo(), Scenario.DUPLICATE_CALLBACK);

        assertThat(result.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(ledgerEntryRepository.countByOrderNo(paying.orderNo())).isEqualTo(2);
        assertThat(callbackRepository.countByOrderNo(paying.orderNo())).isEqualTo(1);
        assertThat(detailsService.details(paying.orderNo()).notifications()).isEmpty();
    }

    @Test
    void outOfOrderFailureDoesNotOverwriteSuccess() {
        PaymentView paying = paying("MOCK_ALIPAY");

        PaymentView result = scenarioService.execute(paying.orderNo(), Scenario.OUT_OF_ORDER);

        assertThat(result.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(callbackRepository.countByOrderNo(paying.orderNo())).isEqualTo(2);
        assertThat(ledgerEntryRepository.countByOrderNo(paying.orderNo())).isEqualTo(2);
        assertThat(channelOrderRepository.findById(paying.orderNo()).orElseThrow().getState())
                .isEqualTo(ChannelState.SUCCESS);
    }

    @Test
    void callbackLostIsFoundByReconcileAndConvergesThroughActiveQuery() {
        PaymentView paying = paying("MOCK_WECHAT");
        PaymentView lost = scenarioService.execute(paying.orderNo(), Scenario.CALLBACK_LOST);
        assertThat(lost.status()).isEqualTo(PaymentStatus.PAYING);
        assertThat(channelOrderRepository.findById(paying.orderNo()).orElseThrow().getState())
                .isEqualTo(ChannelState.SUCCESS);

        assertThat(reconcileService.reconcile().onlyInChannel()).contains(paying.orderNo());

        PaymentView queried = queryService.query(paying.orderNo());
        assertThat(queried.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(ledgerEntryRepository.countByOrderNo(paying.orderNo())).isEqualTo(2);
        assertThat(reconcileService.reconcile().onlyInChannel()).doesNotContain(paying.orderNo());
    }

    @Test
    void timeoutBecomesProcessingInsteadOfFailureThenQuerySucceeds() {
        PaymentView paying = paying("MOCK_ALIPAY");

        PaymentView timeout = scenarioService.execute(paying.orderNo(), Scenario.TIMEOUT);
        assertThat(timeout.status()).isEqualTo(PaymentStatus.PROCESSING);
        assertThat(timeout.status()).isNotEqualTo(PaymentStatus.FAILED);
        assertThat(ledgerEntryRepository.countByOrderNo(paying.orderNo())).isZero();

        assertThat(queryService.query(paying.orderNo()).status()).isEqualTo(PaymentStatus.SUCCESS);
    }

    @Test
    void refundHasIndependentIdempotencyAndCannotExceedOriginalAmount() {
        PaymentView paying = paying("MOCK_WECHAT");
        scenarioService.execute(paying.orderNo(), Scenario.SUCCESS);
        String refundKey = key();

        PaymentView partial = refundService.refund(paying.orderNo(), new RefundRequest("500"), refundKey);
        PaymentView repeated = refundService.refund(paying.orderNo(), new RefundRequest("500"), refundKey);

        assertThat(partial.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(partial.refundedAmountFen()).isEqualTo("500");
        assertThat(repeated.refundedAmountFen()).isEqualTo("500");
        assertThat(refundRepository.countByOrderNo(paying.orderNo())).isEqualTo(1);

        assertThatThrownBy(() -> refundService.refund(paying.orderNo(), new RefundRequest("100"), refundKey))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("REFUND_IDEMPOTENCY_KEY_REUSED"));
        assertThatThrownBy(() -> refundService.refund(paying.orderNo(), new RefundRequest("1491"), key()))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("REFUND_AMOUNT_EXCEEDED"));
        assertThatThrownBy(() -> refundService.refund(paying.orderNo(), new RefundRequest("0"), key()))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("INVALID_REFUND_AMOUNT"));

        PaymentView fullyRefunded = refundService.refund(paying.orderNo(), new RefundRequest("1490"), key());
        assertThat(fullyRefunded.status()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(fullyRefunded.refundedAmountFen()).isEqualTo("1990");
        assertThat(refundRepository.countByOrderNo(paying.orderNo())).isEqualTo(2);
        assertThat(ledgerEntryRepository.countByOrderNo(paying.orderNo())).isEqualTo(6);
    }

    @Test
    void closeChecksChannelFirstAndUnpaidOrderCanClose() {
        PaymentView lost = paying("MOCK_WECHAT");
        scenarioService.execute(lost.orderNo(), Scenario.CALLBACK_LOST);
        PaymentView closedAfterQuery = closeService.close(lost.orderNo());
        assertThat(closedAfterQuery.status()).isEqualTo(PaymentStatus.SUCCESS);

        PaymentView unpaid = paymentService.create(request("MOCK_ALIPAY"), key());
        PaymentView closed = closeService.close(unpaid.orderNo());
        assertThat(closed.status()).isEqualTo(PaymentStatus.CLOSED);
        assertThat(channelOrderRepository.findById(unpaid.orderNo()).orElseThrow().getState())
                .isEqualTo(ChannelState.CLOSED);
    }

    @Test
    void balancePaymentUsesConditionalDebitAndWritesLedger() {
        long before = balanceRepository.findById("demo-user").orElseThrow().getBalanceFen();
        PaymentView created = paymentService.create(request("BALANCE"), key());

        PaymentView paid = paymentService.prepay(created.orderNo());

        assertThat(paid.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(balanceRepository.findById("demo-user").orElseThrow().getBalanceFen())
                .isEqualTo(before - Long.parseLong(created.amountFen()));
        assertThat(ledgerEntryRepository.countByOrderNo(created.orderNo())).isEqualTo(2);
        assertThat(channelOrderRepository.findById(created.orderNo()).orElseThrow().getState())
                .isEqualTo(ChannelState.SUCCESS);
    }

    @Test
    void notificationConsumerIsIdempotentByEventId() {
        PaymentView payment = paymentService.create(request("MOCK_WECHAT"), key());
        OutboxEvent event = outboxEventRepository.findByOrderNoOrderByIdAsc(payment.orderNo()).get(0);
        OutboxMessage message = new OutboxMessage(event.getId(), event.getEventType(), event.getOrderNo(), event.getPayload());

        notificationConsumer.consume(message);
        notificationConsumer.consume(message);

        assertThat(notificationRepository.findByOrderNoOrderByCreatedAtAsc(payment.orderNo())).hasSize(1);
    }

    @Test
    void hmacRejectsTamperedSignatureAndExpiredTimestamp() {
        SignedCallback callback = signer.sign(new CallbackPayload("P-any", "CH-any", "1990", "SUCCESS"));
        SignedCallback tampered = new SignedCallback(callback.rawBody(), callback.timestamp(), callback.nonce(), "00");
        SignedCallback expired = new SignedCallback(callback.rawBody(), "1", callback.nonce(), callback.signature());

        assertThatThrownBy(() -> signer.verify(tampered.rawBody(), tampered.timestamp(), tampered.nonce(), tampered.signature()))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        assertThatThrownBy(() -> signer.verify(expired.rawBody(), expired.timestamp(), expired.nonce(), expired.signature()))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("CALLBACK_EXPIRED"));
    }

    @Test
    void verifiedSuccessCallbackMayArriveBeforePrepay() {
        PaymentView created = paymentService.create(request("MOCK_WECHAT"), key());
        var channel = channelOrderRepository.findById(created.orderNo()).orElseThrow();
        SignedCallback earlySuccess = signer.sign(new CallbackPayload(created.orderNo(), channel.getChannelTradeNo(),
                Long.toString(channel.getAmountFen()), "SUCCESS"));

        PaymentView result = callbackService.handle(earlySuccess);

        assertThat(result.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(ledgerEntryRepository.countByOrderNo(created.orderNo())).isEqualTo(2);
    }

    @Test
    void lateSuccessDoesNotOverwriteClosedButIsVisibleToReconciliation() {
        PaymentView paying = paying("MOCK_WECHAT");
        closeService.close(paying.orderNo());
        var channel = channelOrderRepository.findById(paying.orderNo()).orElseThrow();
        SignedCallback lateSuccess = signer.sign(new CallbackPayload(paying.orderNo(), channel.getChannelTradeNo(),
                Long.toString(channel.getAmountFen()), "SUCCESS"));

        PaymentView result = callbackService.handle(lateSuccess);

        assertThat(result.status()).isEqualTo(PaymentStatus.CLOSED);
        assertThat(channelOrderRepository.findById(paying.orderNo()).orElseThrow().getState())
                .isEqualTo(ChannelState.SUCCESS);
        assertThat(reconcileService.reconcile().onlyInChannel()).contains(paying.orderNo());
        assertThat(ledgerEntryRepository.countByOrderNo(paying.orderNo())).isZero();
    }

    private PaymentView paying(String channel) {
        PaymentView created = paymentService.create(request(channel), key());
        PaymentView paying = paymentService.prepay(created.orderNo());
        assertThat(paying.status()).isEqualTo(PaymentStatus.PAYING);
        return paying;
    }

    private CreatePaymentRequest request(String channel) {
        return new CreatePaymentRequest("M-" + UUID.randomUUID(), "demo-user",
                "PAYMENT_BASICS", 1, channel);
    }

    private String key() {
        return "K-" + UUID.randomUUID();
    }
}
