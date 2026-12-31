package com.notrevefc.store.payment.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    boolean existsByPaymentId(long paymentId);

    Optional<Refund> findByPaymentId(long paymentId);

    List<Refund> findByPaymentIdIn(Collection<Long> paymentIds);

    @Query("select r.id from Refund r where r.paymentId = :paymentId")
    Optional<Long> findIdByPaymentId(long paymentId);

    /** 환불을 요청할 시각이 지난 환불을 오래된 순서로 찾는다. */
    @Query("select r.id from Refund r where r.status = :status and r.nextAttemptAt <= :now order by r.nextAttemptAt")
    List<Long> findIdsToAttempt(RefundStatus status, Instant now, Limit limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Refund r where r.id = :id")
    Optional<Refund> findByIdForUpdate(long id);
}
