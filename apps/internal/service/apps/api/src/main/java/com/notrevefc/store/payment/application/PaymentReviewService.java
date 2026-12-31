package com.notrevefc.store.payment.application;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.payment.domain.Payment;
import com.notrevefc.store.payment.domain.PaymentErrorCode;
import com.notrevefc.store.payment.domain.PaymentRepository;
import com.notrevefc.store.payment.domain.PaymentReview;
import com.notrevefc.store.payment.domain.PaymentReviewRepository;
import com.notrevefc.store.payment.domain.PaymentReviewType;
import com.notrevefc.store.payment.domain.Refund;
import com.notrevefc.store.payment.domain.RefundRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 사람이 확인해야 하는 결제의 목록. 목록은 최신순이다. */
@Service
public class PaymentReviewService {

    private static final Sort LATEST = Sort.by("id").descending();

    private final PaymentReviewRepository reviews;
    private final PaymentRepository payments;
    private final RefundRepository refunds;

    PaymentReviewService(PaymentReviewRepository reviews, PaymentRepository payments, RefundRepository refunds) {
        this.reviews = reviews;
        this.payments = payments;
        this.refunds = refunds;
    }

    /**
     * 확인할 항목을 올린다. 닫힌 항목이 있으면 다시 연다.
     * 같은 항목을 동시에 올리지 않도록, 결제나 환불을 잠그고 상태를 바꾼 트랜잭션에서 호출해야 한다.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void open(long paymentId, PaymentReviewType type) {
        find(paymentId, type).ifPresentOrElse(PaymentReview::reopen,
                () -> reviews.save(new PaymentReview(paymentId, type)));
    }

    /** 문제가 풀린 항목을 닫는다. 없거나 이미 닫혔으면 그대로 둔다. 상태를 바꾼 트랜잭션에서 호출해야 한다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void close(long paymentId, PaymentReviewType type) {
        find(paymentId, type).ifPresent(PaymentReview::close);
    }

    private Optional<PaymentReview> find(long paymentId, PaymentReviewType type) {
        return reviews.findIdByPaymentIdAndType(paymentId, type).flatMap(reviews::findByIdForUpdate);
    }

    @Transactional(readOnly = true)
    public Page<ListedReview> list(boolean resolved, PageQuery page) {
        Pageable pageable = page.toPageable(LATEST);
        Page<PaymentReview> found = resolved ? reviews.findByResolvedAtIsNotNull(pageable)
                : reviews.findByResolvedAtIsNull(pageable);
        // 결제와 환불은 항목마다 조회하지 않고 한 번에 가져온다.
        List<Long> paymentIds = found.stream().map(PaymentReview::getPaymentId).distinct().toList();
        Map<Long, Payment> paymentsById = payments.findAllById(paymentIds).stream()
                .collect(Collectors.toMap(Payment::getId, Function.identity()));
        Map<Long, Refund> refundsByPaymentId = refunds.findByPaymentIdIn(paymentIds).stream()
                .collect(Collectors.toMap(Refund::getPaymentId, Function.identity()));
        return found.map(review -> new ListedReview(review, paymentsById.get(review.getPaymentId()),
                refundsByPaymentId.get(review.getPaymentId())));
    }

    @Transactional
    public void resolve(long id, long adminId, String note) {
        reviews.findByIdForUpdate(id).orElseThrow(PaymentReviewService::reviewNotFound).resolve(adminId, note);
    }

    /** 실패로 끝난 환불을 처음부터 다시 시도하게 한다. 항목은 환불이 완료되면 닫힌다. */
    @Transactional
    public void retryRefund(long id) {
        PaymentReview review = reviews.findById(id).orElseThrow(PaymentReviewService::reviewNotFound);
        refunds.findIdByPaymentId(review.getPaymentId())
                .flatMap(refunds::findByIdForUpdate)
                .orElseThrow(() -> new BusinessException(PaymentErrorCode.REFUND_NOT_RETRYABLE))
                .retry();
    }

    private static BusinessException reviewNotFound() {
        return new BusinessException(PaymentErrorCode.PAYMENT_REVIEW_NOT_FOUND);
    }

    /** @param refund 환불하지 않으면 {@code null} */
    public record ListedReview(PaymentReview review, Payment payment, Refund refund) {
    }
}
