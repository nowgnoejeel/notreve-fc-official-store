package com.notrevefc.store.payment;

/**
 * 주문 금액과 다르게 승인됐다. 승인된 금액은 결제 쪽에서 환불한다.
 * 결제 결과를 저장하는 트랜잭션 안에서 알리므로, 처리하지 못하면 결제 결과와 환불도 되돌아간다.
 */
public record PaymentAmountMismatched(long orderId, long memberId) {
}
