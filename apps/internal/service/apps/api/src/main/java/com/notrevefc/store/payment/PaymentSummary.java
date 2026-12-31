package com.notrevefc.store.payment;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

/**
 * 주문 하나의 결제와 환불 현황. 금액은 펜스 단위다.
 *
 * @param approvedAmount 승인되지 않았으면 {@code null}
 * @param refundStatus 환불하지 않으면 {@code null}. 금액과 사유도 같다.
 */
public record PaymentSummary(String status, int amount, @Nullable Integer approvedAmount, Instant requestedAt,
        @Nullable String refundStatus, @Nullable Integer refundAmount, @Nullable String refundReason) {
}
