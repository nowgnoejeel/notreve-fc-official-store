package com.notrevefc.store.payment.domain;

public enum PaymentStatus {

    /** 결제사에 요청했고 아직 결과를 모른다. */
    REQUESTED,
    /** 승인된 금액이 요청한 금액과 다를 수 있다. */
    APPROVED,
    DECLINED,
    /** 결제사에 기록이 없다. 나중에 승인된 것으로 밝혀지면 환불한다. */
    FAILED,
    /** 30분이 지나도 결과를 몰라 주문을 만료시켰다. 24시간까지 더 조회한다. */
    UNKNOWN
}
