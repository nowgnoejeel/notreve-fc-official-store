package com.notrevefc.store.payment.domain;

public enum PaymentStatus {

    /** 결제사에 요청했고 아직 결과를 모른다. */
    REQUESTED,
    APPROVED,
    DECLINED
}
