package com.notrevefc.store.payment.domain;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PaymentReviewRepository extends JpaRepository<PaymentReview, Long> {

    Page<PaymentReview> findByResolvedAtIsNull(Pageable pageable);

    Page<PaymentReview> findByResolvedAtIsNotNull(Pageable pageable);

    /**
     * 잠글 항목을 찾을 때 쓴다. 없는 항목을 조건으로 찾으면서 잠그면 다른 결제의 항목 추가와 교착될 수 있으므로,
     * 찾은 ID를 {@link #findByIdForUpdate}로 잠근다.
     */
    @Query("select r.id from PaymentReview r where r.paymentId = :paymentId and r.type = :type")
    Optional<Long> findIdByPaymentIdAndType(long paymentId, PaymentReviewType type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from PaymentReview r where r.id = :id")
    Optional<PaymentReview> findByIdForUpdate(long id);
}
