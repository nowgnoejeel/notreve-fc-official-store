package com.notrevefc.store.order.domain;

/**
 * 주문 목록에 보여줄 항목 요약.
 *
 * @param firstProductName 장바구니에 가장 먼저 담은 상품
 * @param itemCount 수량의 합이 아니라 항목 수
 */
public record OrderItemSummary(long orderId, String firstProductName, long itemCount) {
}
