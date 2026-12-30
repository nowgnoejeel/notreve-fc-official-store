package com.notrevefc.store.payment.domain;

public enum PaymentStatus {

    /** 결제사에 요청했고 아직 결과를 모른다. */
    REQUESTED,
    APPROVED,
    DECLINED,
    /** 결제사에 기록이 없다. */
    FAILED,
    /** 30분이 지나도 결과를 몰라 주문을 만료시켰다. */
    UNKNOWN
}
