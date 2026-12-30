package com.fakepay;

import java.util.HashMap;
import java.util.Map;

/**
 * 결제 하나의 기록. 바뀔 때마다 새로 만든다.
 *
 * @param amount 승인되면 승인한 금액
 * @param refunds 환불 번호별 금액
 */
record Payment(String reference, TestCard card, PaymentStatus status, int amount, Map<String, Integer> refunds) {

    static Payment processing(String reference, TestCard card, int amount) {
        return new Payment(reference, card, PaymentStatus.PROCESSING, amount, Map.of());
    }

    Payment complete() {
        return new Payment(reference, card, card.result(), card.approvedAmount(amount), refunds);
    }

    boolean canRefund(int refundAmount) {
        return status == PaymentStatus.APPROVED && refundAmount <= amount - refundedAmount();
    }

    Payment refund(String refundReference, int refundAmount) {
        Map<String, Integer> added = new HashMap<>(refunds);
        added.put(refundReference, refundAmount);
        return new Payment(reference, card, status, amount, Map.copyOf(added));
    }

    int refundedAmount() {
        return refunds.values().stream().mapToInt(Integer::intValue).sum();
    }
}
