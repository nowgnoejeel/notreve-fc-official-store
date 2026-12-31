package com.notrevefc.store.payment.domain;

public enum RefundStatus {

    /** 환불을 요청하기 전이거나 다시 시도할 예정이다. */
    PENDING,
    COMPLETED,
    /** 정한 횟수만큼 시도했지만 환불을 확인하지 못했다. */
    FAILED
}
