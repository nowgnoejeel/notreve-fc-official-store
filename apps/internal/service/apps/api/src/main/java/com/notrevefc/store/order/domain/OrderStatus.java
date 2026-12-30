package com.notrevefc.store.order.domain;

public enum OrderStatus {

    PENDING_PAYMENT,
    CANCELLED,
    EXPIRED;

    boolean canChangeTo(OrderStatus next) {
        return this == PENDING_PAYMENT && (next == CANCELLED || next == EXPIRED);
    }
}
