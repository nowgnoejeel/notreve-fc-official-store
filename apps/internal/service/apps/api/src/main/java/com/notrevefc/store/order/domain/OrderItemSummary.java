package com.notrevefc.store.order.domain;

/**
 * 주문 목록에 보여줄 항목 요약.
 *
 * @param firstProductId 장바구니에 가장 먼저 담은 상품
 * @param firstProductName 주문한 때의 이름
 * @param itemCount 수량의 합이 아니라 항목 수
 */
public record OrderItemSummary(long orderId, long firstProductId, String firstProductName, long itemCount) {
}
