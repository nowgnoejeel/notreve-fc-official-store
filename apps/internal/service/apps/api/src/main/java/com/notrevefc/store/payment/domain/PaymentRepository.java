package com.notrevefc.store.payment.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByOrderId(long orderId);

    @Query("select p.id from Payment p where p.reference = :reference")
    Optional<Long> findIdByReference(String reference);

    @Query("select p.id from Payment p where p.orderId = :orderId")
    Optional<Long> findIdByOrderId(long orderId);

    /**
     * 요청한 지 오래된 결제를 찾는다. 인덱스로 찾도록 조회할 시각이 있는 결제로 좁힌다.
     * 결과를 기다리는 결제에는 항상 조회할 시각이 있다.
     */
    @Query("""
            select p.id from Payment p
            where p.nextCheckAt is not null and p.status = :status and p.requestedAt <= :requestedUntil
            order by p.requestedAt
            """)
    List<Long> findIdsRequestedUntil(PaymentStatus status, Instant requestedUntil, Limit limit);

    /** 조회할 시각이 지난 결제를 상태와 관계없이 오래된 순서로 찾는다. */
    @Query("select p.id from Payment p where p.nextCheckAt <= :now order by p.nextCheckAt")
    List<Long> findIdsToCheck(Instant now, Limit limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(long id);
}
