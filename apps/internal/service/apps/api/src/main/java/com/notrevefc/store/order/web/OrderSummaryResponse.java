package com.notrevefc.store.order.web;

import java.time.Instant;
import java.util.Map;

import com.notrevefc.store.order.application.OrderQueryService.ListedOrder;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderStatus;
import org.jspecify.annotations.Nullable;

/**
 * 주문 목록의 한 건.
 *
 * @param imageUrl 첫 상품의 현재 대표 사진. 없으면 {@code null}
 * @param itemCount 수량의 합이 아니라 항목 수
 */
record OrderSummaryResponse(String orderNumber, OrderStatus status, String firstProductName,
        @Nullable String imageUrl, long itemCount, int totalAmount, Instant expiresAt, Instant createdAt) {

    /** @param imageUrls 상품 ID별 사진 */
    static OrderSummaryResponse from(ListedOrder listed, Map<Long, String> imageUrls) {
        Order order = listed.order();
        return new OrderSummaryResponse(order.getOrderNumber(), order.getStatus(), listed.items().firstProductName(),
                imageUrls.get(listed.items().firstProductId()), listed.items().itemCount(), order.getTotalAmount(), order.getExpiresAt(), order.getCreatedAt());
    }
}
