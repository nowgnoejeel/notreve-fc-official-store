package com.notrevefc.store.payment.application;

import com.notrevefc.store.payment.PaymentApproved;
import com.notrevefc.store.payment.PaymentRejected;
import com.notrevefc.store.payment.domain.Payment;
import com.notrevefc.store.payment.domain.PaymentRepository;
import com.notrevefc.store.payment.gateway.GatewayResult;
import com.notrevefc.store.payment.gateway.PaymentGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    PaymentService(PaymentRepository payments, PaymentGateway gateway, ApplicationEventPublisher events,
            TransactionTemplate transaction) {
        this.payments = payments;
        this.gateway = gateway;
        this.events = events;
        this.transaction = transaction;
    }

    /** @return 결제 ID */
    @Transactional
    public long request(long orderId, long memberId, int amount) {
        return payments.save(new Payment(orderId, memberId, amount)).getId();
    }

    /** 결제사가 이미 처리했을 수 있으므로, 결과를 모르거나 반영하지 못해도 실패로 알리지 않는다. */
    @Transactional(propagation = Propagation.NEVER)
    public void approve(long paymentId, String cardToken) {
        try {
            Payment payment = payments.findById(paymentId).orElseThrow();
            apply(paymentId, gateway.approve(payment.getReference(), payment.getAmount(), cardToken));
        } catch (RuntimeException exception) {
            log.error("결제 결과를 반영하지 못했습니다: {}", paymentId, exception);
        }
    }

    /**
     * 결제 결과를 결제, 장바구니, 주문, 재고에 한 번에 반영한다. 이미 결과가 정해졌으면 아무것도 하지 않는다.
     * 같은 결과가 여러 경로로 동시에 와도 한 번만 반영하도록 결제를 먼저 잠근다. 잠그기 전에 다른 조회를 하면
     * 장바구니를 옛 값으로 읽는다.
     */
    public void apply(long paymentId, GatewayResult result) {
        transaction.executeWithoutResult(status -> {
            Payment payment = payments.findByIdForUpdate(paymentId).orElseThrow();
            if (payment.isResolved()) {
                return;
            }
            switch (result) {
                case GatewayResult.Approved(int amount) -> {
                    payment.approve(amount);
                    events.publishEvent(new PaymentApproved(payment.getOrderId(), payment.getMemberId()));
                }
                case GatewayResult.Declined() -> {
                    payment.decline();
                    events.publishEvent(new PaymentRejected(payment.getOrderId(), "결제 거절"));
                }
                case GatewayResult.NotFound(), GatewayResult.Unknown() -> {
                    // 결과를 알 때까지 확인 중으로 둔다.
                }
            }
        });
    }
}
