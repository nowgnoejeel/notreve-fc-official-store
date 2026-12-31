package com.notrevefc.store.order;

/**
 * 결제된 주문이 취소돼 전액 환불한다. 결제하지 않은 주문의 취소는 알리지 않는다.
 * 주문을 바꾼 트랜잭션 안에서 알리므로, 처리하지 못하면 주문도 되돌아간다.
 *
 * @param reason 관리자가 취소했으면 관리자가 적은 사유
 */
public record OrderCancelled(OrderInfo order, String reason) {
}
