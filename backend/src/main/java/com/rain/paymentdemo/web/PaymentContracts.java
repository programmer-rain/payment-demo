/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.web;

import com.rain.paymentdemo.domain.ChannelKind;
import com.rain.paymentdemo.domain.ChannelState;
import com.rain.paymentdemo.domain.Direction;
import com.rain.paymentdemo.domain.LedgerEntry;
import com.rain.paymentdemo.domain.Notification;
import com.rain.paymentdemo.domain.OutboxEvent;
import com.rain.paymentdemo.domain.Payment;
import com.rain.paymentdemo.domain.PaymentCallback;
import com.rain.paymentdemo.domain.PaymentStatus;
import com.rain.paymentdemo.domain.Refund;
import com.rain.paymentdemo.domain.RefundStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class PaymentContracts {

    private PaymentContracts() {
    }

    public record ProductView(String code, String name, String priceFen) {
    }

    public record ChannelView(String code, String label, String description, boolean enabled,
                              long minFen, long maxFen, ChannelKind kind) {
    }

    public record CreatePaymentRequest(
            @NotBlank @Size(max = 80) String merchantOrderNo,
            @NotBlank @Size(max = 80) String userId,
            @NotBlank @Size(max = 40) String productCode,
            @Min(1) int quantity,
            @NotBlank @Size(max = 30) String channel
    ) {
    }

    public record ExecuteRequest(@NotNull Scenario scenario) {
    }

    public enum Scenario {
        SUCCESS,
        FAILED,
        CALLBACK_LOST,
        TIMEOUT,
        DUPLICATE_CALLBACK,
        OUT_OF_ORDER
    }

    public record RefundRequest(
            @NotBlank @Pattern(regexp = "[0-9]+", message = "必须为以分为单位的非负整数字符串")
            String amountFen
    ) {
    }

    public record PaymentView(
            String orderNo,
            String merchantOrderNo,
            String userId,
            String amountFen,
            String currency,
            PaymentStatus status,
            String channel,
            long version,
            Instant createdAt,
            Instant updatedAt,
            String refundedAmountFen
    ) {
        public static PaymentView from(Payment payment) {
            return new PaymentView(
                    payment.getOrderNo(),
                    payment.getMerchantOrderNo(),
                    payment.getUserId(),
                    Long.toString(payment.getAmountFen()),
                    payment.getCurrency(),
                    payment.getStatus(),
                    payment.getChannel(),
                    payment.getVersion(),
                    payment.getCreatedAt(),
                    payment.getUpdatedAt(),
                    Long.toString(payment.getRefundedAmountFen())
            );
        }
    }

    public record LedgerEntryView(String entryNo, String accountId, Direction direction,
                                  String amountFen, Instant createdAt) {
        public static LedgerEntryView from(LedgerEntry entry) {
            return new LedgerEntryView(entry.getEntryNo(), entry.getAccountId(), entry.getDirection(),
                    Long.toString(entry.getAmountFen()), entry.getCreatedAt());
        }
    }

    public record OutboxEventView(String id, String eventType, String status, int retryCount,
                                  Instant createdAt, Instant sentAt) {
        public static OutboxEventView from(OutboxEvent event) {
            return new OutboxEventView(Long.toString(event.getId()), event.getEventType(), event.getStatus().name(),
                    event.getRetryCount(), event.getCreatedAt(), event.getSentAt());
        }
    }

    public record CallbackView(String nonce, String result, Instant createdAt) {
        public static CallbackView from(PaymentCallback callback) {
            return new CallbackView(callback.getNonce(), callback.getResult(), callback.getCreatedAt());
        }
    }

    public record NotificationView(String eventId, String eventType, Instant createdAt) {
        public static NotificationView from(Notification notification) {
            return new NotificationView(Long.toString(notification.getEventId()),
                    notification.getEventType(), notification.getCreatedAt());
        }
    }

    public record RefundView(String refundNo, String amountFen, RefundStatus status, Instant createdAt) {
        public static RefundView from(Refund refund) {
            return new RefundView(refund.getRefundNo(), Long.toString(refund.getAmountFen()),
                    refund.getStatus(), refund.getCreatedAt());
        }
    }

    public record PaymentDetailsView(
            PaymentView payment,
            List<LedgerEntryView> ledgerEntries,
            List<OutboxEventView> outboxEvents,
            List<CallbackView> callbacks,
            List<NotificationView> notifications,
            ChannelState channelState,
            List<RefundView> refunds
    ) {
    }

    public record ReconcileView(List<String> onlyInChannel, List<String> onlyInLocal,
                                List<String> amountDiff) {
    }
}
