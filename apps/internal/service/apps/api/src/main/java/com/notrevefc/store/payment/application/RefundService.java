package com.notrevefc.store.payment.application;

import java.time.Instant;
import java.util.List;

import com.notrevefc.store.payment.domain.Payment;
import com.notrevefc.store.payment.domain.PaymentRepository;
import com.notrevefc.store.payment.domain.PaymentReviewType;
import com.notrevefc.store.payment.domain.Refund;
import com.notrevefc.store.payment.domain.RefundRepository;
import com.notrevefc.store.payment.domain.RefundStatus;
import com.notrevefc.store.payment.gateway.PaymentGateway;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class RefundService {

    private static final Limit MAX_REFUNDS = Limit.of(100);

    private final RefundRepository refunds;
    private final PaymentRepository payments;
    private final PaymentReviewService reviewService;
    private final PaymentGateway gateway;
    private final TransactionTemplate transaction;

    RefundService(RefundRepository refunds, PaymentRepository payments, PaymentReviewService reviewService,
            PaymentGateway gateway, TransactionTemplate transaction) {
        this.refunds = refunds;
        this.payments = payments;
        this.reviewService = reviewService;
        this.gateway = gateway;
        this.transaction = transaction;
    }

    /** 승인된 금액 전액의 환불을 등록한다. 이미 있으면 그대로 둔다. */
    @Transactional
    public void register(long orderId, String reason) {
        Payment payment = payments.findIdByOrderId(orderId).flatMap(payments::findByIdForUpdate).orElseThrow();
        if (!refunds.existsByPaymentId(payment.getId())) {
            refunds.save(new Refund(payment.getId(), payment.requireApprovedAmount(), reason));
        }
    }

    public List<Long> findIdsToAttempt() {
        return refunds.findIdsToAttempt(RefundStatus.PENDING, Instant.now(), MAX_REFUNDS);
    }

    /** 결제사에 환불을 요청하고 결과를 저장한다. 다른 서버가 먼저 시도했으면 아무것도 하지 않는다. */
    @Transactional(propagation = Propagation.NEVER)
    public void attempt(long refundId) {
        Attempt attempt = transaction.execute(status -> start(refundId));
        if (attempt == null) {
            return;
        }
        boolean refunded = gateway.refund(attempt.paymentReference(), attempt.refundReference(), attempt.amount());
        transaction.executeWithoutResult(status -> finish(refundId, refunded));
    }

    /**
     * 겹친 작업이 같은 환불을 다시 요청하지 않고, 서버가 꺼져도 나중에 다시 시도하도록 다음 시각을 먼저 저장한다.
     *
     * @return 요청할 필요가 없으면 {@code null}
     */
    private Attempt start(long refundId) {
        Instant now = Instant.now();
        Refund refund = refunds.findByIdForUpdate(refundId).orElseThrow();
        if (!refund.isAttemptDue(now)) {
            return null;
        }
        if (!refund.hasAttemptsLeft()) {
            // 마지막 시도의 결과를 저장하지 못했다.
            fail(refund);
            return null;
        }
        refund.startAttempt(now);
        Payment payment = payments.findById(refund.getPaymentId()).orElseThrow();
        return new Attempt(payment.getReference(), refund.getReference(), refund.getAmount());
    }

    private void finish(long refundId, boolean refunded) {
        Refund refund = refunds.findByIdForUpdate(refundId).orElseThrow();
        if (!refund.isPending()) {
            return;
        }
        if (refunded) {
            refund.complete();
            reviewService.close(refund.getPaymentId(), PaymentReviewType.REFUND_FAILED);
        } else if (!refund.hasAttemptsLeft()) {
            fail(refund);
        }
    }

    private void fail(Refund refund) {
        refund.fail();
        reviewService.open(refund.getPaymentId(), PaymentReviewType.REFUND_FAILED);
    }

    private record Attempt(String paymentReference, String refundReference, int amount) {
    }
}
