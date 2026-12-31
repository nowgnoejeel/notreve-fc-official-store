package com.notrevefc.store.order;

/** 상품을 발송했다. 주문을 바꾼 트랜잭션 안에서 알리므로, 처리하지 못하면 주문도 되돌아간다. */
public record OrderShipped(OrderInfo order, String carrier, String trackingNumber) {
}
