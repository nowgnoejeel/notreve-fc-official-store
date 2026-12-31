package com.notrevefc.store.payment.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.payment.PaymentAmountMismatched;
import com.notrevefc.store.payment.PaymentApproved;
import com.notrevefc.store.payment.PaymentRejected;
import com.notrevefc.store.payment.PaymentSummary;
import com.notrevefc.store.payment.PaymentUnresolved;
import com.notrevefc.store.payment.domain.Payment;
import com.notrevefc.store.payment.domain.PaymentErrorCode;
import com.notrevefc.store.payment.domain.PaymentRepository;
import com.notrevefc.store.payment.domain.PaymentReviewType;
import com.notrevefc.store.payment.domain.PaymentStatus;
import com.notrevefc.store.payment.domain.Refund;
import com.notrevefc.store.payment.domain.RefundRepository;
import com.notrevefc.store.payment.gateway.GatewayResult;
import com.notrevefc.store.payment.gateway.PaymentGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final Limit MAX_CHECKS = Limit.of(100);
    private static final Limit MAX_GIVE_UPS = Limit.of(1000);

    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final RefundService refundService;
    private final PaymentReviewService reviewService;
    private final PaymentGateway gateway;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    PaymentService(PaymentRepository payments, RefundRepository refunds, RefundService refundService,
            PaymentReviewService reviewService, PaymentGateway gateway, ApplicationEventPublisher events,
            TransactionTemplate transaction) {
        this.payments = payments;
        this.refunds = refunds;
        this.refundService = refundService;
        this.reviewService = reviewService;
        this.gateway = gateway;
        this.events = events;
        this.transaction = transaction;
    }

    /** @return 결제 ID */
    @Transactional
    public long request(long orderId, long memberId, int amount) {
        return payments.save(new Payment(orderId, memberId, amount)).getId();
    }

    @Transactional(readOnly = true)
    public Optional<PaymentSummary> find(long orderId) {
        return payments.findByOrderId(orderId).map(payment -> {
            Refund refund = refunds.findByPaymentId(payment.getId()).orElse(null);
            return new PaymentSummary(payment.getStatus().name(), payment.getAmount(), payment.getApprovedAmount(),
                    payment.getRequestedAt(), refund == null ? null : refund.getStatus().name(),
                    refund == null ? null : refund.getAmount(), refund == null ? null : refund.getReason());
        });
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

    /** 결제사가 알려온 결과를 반영한다. 반영하지 못하면 예외를 던진다. */
    @Transactional(propagation = Propagation.NEVER)
    public void applyNotification(String reference, GatewayResult result) {
        long paymentId = payments.findIdByReference(reference)
                .orElseThrow(() -> new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND));
        apply(paymentId, result);
    }

    public List<Long> findIdsToCheck() {
        return payments.findIdsToCheck(Instant.now(), MAX_CHECKS);
    }

    /** 결제사에 결과를 조회해 반영한다. 다른 서버가 먼저 조회했거나 조회할 기간이 지났으면 조회하지 않는다. */
    @Transactional(propagation = Propagation.NEVER)
    public void check(long paymentId) {
        Instant now = Instant.now();
        // 결제사가 느리거나 반영에 실패해도 다른 결제가 밀리지 않도록 다음 조회 시각을 먼저 저장한다.
        Payment payment = transaction.execute(status -> {
            Payment locked = payments.findByIdForUpdate(paymentId).orElseThrow();
            if (!locked.isCheckDue(now)) {
                return null;
            }
            locked.scheduleNextCheck(now);
            return locked.isCheckOver(now) ? null : locked;
        });
        if (payment == null) {
            return;
        }
        GatewayResult result = gateway.find(payment.getReference());
        if (result instanceof GatewayResult.NotFound && payment.isEarly(now)) {
            return;
        }
        apply(paymentId, result);
    }

    public List<Long> findIdsToGiveUp() {
        return payments.findIdsRequestedUntil(PaymentStatus.REQUESTED, Instant.now().minus(Payment.MAX_WAIT),
                MAX_GIVE_UPS);
    }

    /** 오래 기다린 결제를 결과 불명으로 두고 주문을 만료시킨다. 그 사이 결과가 정해졌으면 아무것도 하지 않는다. */
    @Transactional
    public void giveUp(long paymentId) {
        Payment payment = payments.findByIdForUpdate(paymentId).orElseThrow();
        Instant now = Instant.now();
        if (!payment.isWaiting() || !payment.isOverdue(now)) {
            return;
        }
        payment.giveUp(now);
        events.publishEvent(new PaymentUnresolved(payment.getOrderId()));
        reviewService.open(paymentId, PaymentReviewType.RESULT_UNKNOWN);
    }

    /**
     * 결제 결과를 결제, 장바구니, 주문, 재고에 한 번에 반영한다. 이미 승인이나 거절로 정해졌으면 아무것도 하지 않는다.
     * 같은 결과가 여러 경로로 동시에 와도 한 번만 반영하도록 결제를 먼저 잠근다. 잠그기 전에 다른 조회를 하면
     * 장바구니를 옛 값으로 읽는다.
     */
    public void apply(long paymentId, GatewayResult result) {
        transaction.executeWithoutResult(status -> {
            Payment payment = payments.findByIdForUpdate(paymentId).orElseThrow();
            switch (payment.getStatus()) {
                case REQUESTED -> resolve(payment, result, true);
                case UNKNOWN -> {
                    resolve(payment, result, false);
                    // 장바구니를 옛 값으로 읽지 않도록 확인 항목은 이벤트를 처리한 뒤에 조회한다.
                    if (payment.getStatus() != PaymentStatus.UNKNOWN) {
                        reviewService.close(paymentId, PaymentReviewType.RESULT_UNKNOWN);
                    }
                }
                case FAILED -> {
                    // 고객이 이미 다시 주문했을 수 있으므로 주문은 그대로 두고 돈만 돌려준다.
                    if (result instanceof GatewayResult.Approved(int amount)) {
                        payment.approve(amount);
                        refundService.register(payment.getOrderId(), "Late approval of a failed payment");
                        if (amount != payment.getAmount()) {
                            reviewService.open(paymentId, PaymentReviewType.AMOUNT_MISMATCH);
                        }
                    }
                }
                case APPROVED, DECLINED -> {
                    // 이미 반영했다.
                }
            }
        });
    }

    /** @param orderWaiting 주문이 아직 결과를 기다리는지. 결과 불명이 되어 만료된 주문은 결제되지 않았어도 그대로 둔다. */
    private void resolve(Payment payment, GatewayResult result, boolean orderWaiting) {
        switch (result) {
            case GatewayResult.Approved(int amount) -> {
                payment.approve(amount);
                if (amount == payment.getAmount()) {
                    events.publishEvent(new PaymentApproved(payment.getOrderId(), payment.getMemberId()));
                } else {
                    refundService.register(payment.getOrderId(), "Approved amount mismatch");
                    events.publishEvent(new PaymentAmountMismatched(payment.getOrderId(), payment.getMemberId()));
                    reviewService.open(payment.getId(), PaymentReviewType.AMOUNT_MISMATCH);
                }
            }
            case GatewayResult.Declined() -> {
                payment.decline();
                if (orderWaiting) {
                    events.publishEvent(new PaymentRejected(payment.getOrderId(), "Payment declined"));
                }
            }
            case GatewayResult.NotFound() -> {
                payment.fail();
                if (orderWaiting) {
                    events.publishEvent(new PaymentRejected(payment.getOrderId(), "No payment record"));
                }
            }
            case GatewayResult.Unknown() -> {
                // 결과를 알 때까지 그대로 둔다.
            }
        }
    }
}
