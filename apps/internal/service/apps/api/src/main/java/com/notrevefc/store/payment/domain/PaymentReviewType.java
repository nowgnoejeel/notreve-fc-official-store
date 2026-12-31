package com.notrevefc.store.payment.domain;

public enum PaymentReviewType {

    /** 30분이 지나도 결과를 모른다. 결과가 정해지면 닫힌다. */
    RESULT_UNKNOWN,
    /** 요청한 금액과 다르게 승인됐다. 환불해도 까닭을 확인해야 하므로 관리자만 닫는다. */
    AMOUNT_MISMATCH,
    /** 정한 횟수만큼 환불을 시도했지만 모두 실패했다. 다시 시도해 성공하면 닫힌다. */
    REFUND_FAILED
}
