package com.notrevefc.store.payment;

/**
 * 30분이 지나도 결과를 모른다. 나중에 승인된 것으로 밝혀질 수 있다.
 * 결제 상태를 저장하는 트랜잭션 안에서 알리므로, 처리하지 못하면 결제 상태도 되돌아간다.
 */
public record PaymentUnresolved(long orderId) {
}
