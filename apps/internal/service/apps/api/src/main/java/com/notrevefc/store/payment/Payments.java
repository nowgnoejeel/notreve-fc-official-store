package com.notrevefc.store.payment;

import com.notrevefc.store.payment.application.PaymentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 다른 모듈이 쓰는 결제 기능. 결과는 {@link PaymentApproved}, {@link PaymentRejected}, {@link PaymentUnresolved} 이벤트로 알린다. */
@Service
public class Payments {

    private final PaymentService paymentService;

    Payments(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * 결제 기록을 만든다. 주문 상태를 바꾼 트랜잭션에서 호출해야 한다.
     *
     * @param amount 펜스 단위
     * @return 결제 ID
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public long request(long orderId, long memberId, int amount) {
        return paymentService.request(orderId, memberId, amount);
    }

    /**
     * 결제사에 승인을 요청하고 결과를 반영한다. 결과를 모르거나 반영하지 못해도 예외를 던지지 않는다.
     * 응답을 기다리는 동안 DB 연결과 잠금을 쥐지 않도록 트랜잭션 밖에서 호출해야 한다.
     */
    @Transactional(propagation = Propagation.NEVER)
    public void approve(long paymentId, String cardToken) {
        paymentService.approve(paymentId, cardToken);
    }
}
