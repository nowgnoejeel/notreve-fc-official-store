package com.notrevefc.store.payment;

/** 결제되지 않았다. 결제 결과를 저장하는 트랜잭션 안에서 알리므로, 처리하지 못하면 결제 결과도 되돌아간다. */
public record PaymentRejected(long orderId, String reason) {
}
