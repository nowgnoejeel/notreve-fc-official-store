package com.notrevefc.store.order.web;

import java.time.Instant;

import com.notrevefc.store.order.application.OrderQueryService.ListedOrder;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderStatus;

/**
 * 주문 목록의 한 건.
 *
 * @param itemCount 수량의 합이 아니라 항목 수
 */
record OrderSummaryResponse(String orderNumber, OrderStatus status, String firstProductName, long itemCount,
        int totalAmount, Instant expiresAt, Instant createdAt) {

    static OrderSummaryResponse from(ListedOrder listed) {
        Order order = listed.order();
        return new OrderSummaryResponse(order.getOrderNumber(), order.getStatus(), listed.items().firstProductName(),
                listed.items().itemCount(), order.getTotalAmount(), order.getExpiresAt(), order.getCreatedAt());
    }
}
