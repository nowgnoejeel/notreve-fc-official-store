package com.notrevefc.store.order.domain;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /** 항목까지 함께 가져온다. */
    @EntityGraph(attributePaths = "items")
    Optional<Order> findByMemberIdAndIdempotencyKey(long memberId, String idempotencyKey);

    /** 항목까지 함께 가져온다. */
    @EntityGraph(attributePaths = "items")
    List<Order> findByMemberIdAndStatus(long memberId, OrderStatus status);

    /**
     * 잠글 주문을 찾을 때 쓴다. 조건으로 찾으면서 잠그면 다른 회원의 주문과 교착될 수 있으므로,
     * 찾은 ID를 {@link #findByIdForUpdate}로 하나씩 잠그고 상태를 다시 확인해야 한다.
     */
    @Query("select o.id from Order o where o.memberId = :memberId and o.status = :status order by o.id")
    List<Long> findIdsByMemberIdAndStatus(long memberId, OrderStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(long id);
}
