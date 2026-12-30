package com.notrevefc.store.order.domain;

public enum OrderStatus {

    PENDING_PAYMENT,
    /** 결제를 요청했고 아직 결과를 모른다. 결제 시간이 지나도 선점을 유지한다. */
    PAYMENT_CONFIRMING,
    PAID,
    PAYMENT_FAILED,
    CANCELLED,
    EXPIRED;

    boolean canChangeTo(OrderStatus next) {
        return switch (this) {
            case PENDING_PAYMENT -> next == PAYMENT_CONFIRMING || next == CANCELLED || next == EXPIRED;
            case PAYMENT_CONFIRMING -> next == PAID || next == PAYMENT_FAILED || next == CANCELLED || next == EXPIRED;
            // 만료된 뒤에 승인이 도착할 수 있다.
            case EXPIRED -> next == PAID || next == CANCELLED;
            case PAID, PAYMENT_FAILED, CANCELLED -> false;
        };
    }
}
