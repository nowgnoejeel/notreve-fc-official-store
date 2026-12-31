package com.notrevefc.store.order.domain;

public enum OrderStatus {

    PENDING_PAYMENT,
    /** 결제를 요청했고 아직 결과를 모른다. 결제 시간이 지나도 선점을 유지한다. */
    PAYMENT_CONFIRMING,
    PAID,
    /** 관리자가 상품을 준비하고 있다. */
    PREPARING,
    /** 마킹이나 배지를 붙이고 있다. 마킹 주문만 거친다. */
    MARKING,
    SHIPPED,
    DELIVERED,
    PAYMENT_FAILED,
    CANCELLED,
    EXPIRED;

    /** 결제를 요청해 결과를 기다리거나 이미 결제된 주문인지. 다시 결제하면 안 된다. */
    public boolean isPaidOrConfirming() {
        return switch (this) {
            case PAYMENT_CONFIRMING, PAID, PREPARING, MARKING, SHIPPED, DELIVERED -> true;
            case PENDING_PAYMENT, PAYMENT_FAILED, CANCELLED, EXPIRED -> false;
        };
    }

    boolean canChangeTo(OrderStatus next) {
        return switch (this) {
            case PENDING_PAYMENT -> next == PAYMENT_CONFIRMING || next == CANCELLED || next == EXPIRED;
            case PAYMENT_CONFIRMING -> next == PAID || next == PAYMENT_FAILED || next == CANCELLED || next == EXPIRED;
            // 만료된 뒤에 승인이 도착할 수 있다.
            case EXPIRED -> next == PAID || next == CANCELLED;
            case PAID -> next == PREPARING || next == CANCELLED;
            case PREPARING -> next == MARKING || next == SHIPPED || next == CANCELLED;
            case MARKING -> next == SHIPPED || next == CANCELLED;
            case SHIPPED -> next == DELIVERED;
            case DELIVERED, PAYMENT_FAILED, CANCELLED -> false;
        };
    }
}
