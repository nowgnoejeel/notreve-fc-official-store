package com.fakepay;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** 결제 기록을 메모리에 보관한다. 같은 결제의 변경은 차례로 처리한다. */
@Component
class PaymentStore {

    private final ConcurrentMap<String, Payment> payments = new ConcurrentHashMap<>();

    /** @return 같은 번호의 결제가 이미 있으면 {@code false} */
    boolean start(Payment payment) {
        return payments.putIfAbsent(payment.reference(), payment) == null;
    }

    Payment complete(String reference) {
        return payments.computeIfPresent(reference, (key, payment) -> payment.complete());
    }

    Optional<Payment> find(String reference) {
        return Optional.ofNullable(payments.get(reference));
    }

    /**
     * 같은 환불 번호로는 한 번만 환불한다.
     *
     * @return 그 번호로 환불한 금액
     */
    int refund(String reference, String refundReference, int amount) {
        Payment refunded = payments.computeIfPresent(reference, (key, payment) -> {
            if (payment.refunds().containsKey(refundReference)) {
                return payment;
            }
            if (!payment.canRefund(amount)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "환불할 수 없는 결제이거나 남은 금액보다 많습니다.");
            }
            if (payment.card() == TestCard.REFUND_FAIL) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "환불에 실패했습니다.");
            }
            return payment.refund(refundReference, amount);
        });
        if (refunded == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "결제를 찾을 수 없습니다.");
        }
        return refunded.refunds().get(refundReference);
    }
}
