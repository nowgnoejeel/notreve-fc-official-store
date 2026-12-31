package com.notrevefc.store.order;

/** 결제가 완료돼 주문이 확정됐다. 주문을 바꾼 트랜잭션 안에서 알리므로, 처리하지 못하면 주문도 되돌아간다. */
public record OrderPaid(OrderInfo order) {
}
