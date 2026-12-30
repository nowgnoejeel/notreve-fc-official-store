package com.fakepay;

import java.util.Arrays;

/** 재현할 상황을 고르는 테스트용 카드. */
enum TestCard {

    APPROVE("tok_approve"),
    DECLINE("tok_decline"),
    /** 승인하지만 응답을 붙잡고 알림도 보내지 않아, 조회해야만 결과를 알 수 있다. */
    RESPONSE_LOST("tok_response_lost"),
    DUPLICATE_NOTIFICATION("tok_duplicate_notification"),
    REFUND_FAIL("tok_refund_fail"),
    AMOUNT_MISMATCH("tok_amount_mismatch"),
    /** 한참 처리 중으로 있다가 승인한다. */
    LATE_APPROVAL("tok_late_approval");

    private final String token;

    TestCard(String token) {
        this.token = token;
    }

    /** 모르는 카드는 거절한다. */
    static TestCard of(String token) {
        return Arrays.stream(values()).filter(card -> card.token.equals(token)).findFirst().orElse(DECLINE);
    }

    PaymentStatus result() {
        return this == DECLINE ? PaymentStatus.DECLINED : PaymentStatus.APPROVED;
    }

    int approvedAmount(int requested) {
        return this == AMOUNT_MISMATCH ? requested + 100 : requested;
    }

    boolean holdsResponse() {
        return this == RESPONSE_LOST || this == LATE_APPROVAL;
    }

    int notifications() {
        return switch (this) {
            case RESPONSE_LOST -> 0;
            case DUPLICATE_NOTIFICATION -> 3;
            default -> 1;
        };
    }
}
