package com.notrevefc.store.shipping;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

/**
 * 발송한 주문의 배송 현황.
 *
 * @param deliveredAt 배송이 끝나지 않았으면 {@code null}
 */
public record ShipmentSummary(String carrier, String trackingNumber, Instant shippedAt,
        @Nullable Instant deliveredAt) {
}
