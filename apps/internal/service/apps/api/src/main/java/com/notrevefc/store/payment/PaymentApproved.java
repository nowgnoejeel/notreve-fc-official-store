package com.notrevefc.store.payment;

/**
 * 주문 금액대로 승인됐다. {@link PaymentUnresolved}를 알린 뒤에 올 수도 있다.
 * 결제 결과를 저장하는 트랜잭션 안에서 알리므로, 처리하지 못하면 결제 결과도 되돌아간다.
 */
public record PaymentApproved(long orderId, long memberId) {
}
