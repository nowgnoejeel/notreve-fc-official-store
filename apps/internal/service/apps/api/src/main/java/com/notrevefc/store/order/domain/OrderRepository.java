package com.notrevefc.store.order.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    /** 항목까지 함께 가져온다. */
    @EntityGraph(attributePaths = "items")
    Optional<Order> findByMemberIdAndIdempotencyKey(long memberId, String idempotencyKey);

    /** 항목까지 함께 가져온다. */
    @EntityGraph(attributePaths = "items")
    List<Order> findByMemberIdAndStatus(long memberId, OrderStatus status);

    Page<Order> findByMemberId(long memberId, Pageable pageable);

    /** 항목까지 함께 가져온다. */
    @EntityGraph(attributePaths = "items")
    Optional<Order> findByMemberIdAndOrderNumber(long memberId, String orderNumber);

    /** 항목까지 함께 가져온다. */
    @EntityGraph(attributePaths = "items")
    Optional<Order> findByOrderNumber(String orderNumber);

    @Query("""
            select new com.notrevefc.store.order.domain.OrderItemSummary(first.order.id, first.productId,
                first.productName,
                (select count(item) from OrderItem item where item.order = first.order))
            from OrderItem first
            where first.order.id in :orderIds
              and first.id = (select min(item.id) from OrderItem item where item.order = first.order)
            """)
    List<OrderItemSummary> summarizeItems(Collection<Long> orderIds);

    /**
     * 잠글 주문을 찾을 때 쓴다. 조건으로 찾으면서 잠그면 다른 회원의 주문과 교착될 수 있으므로,
     * 찾은 ID를 {@link #findByIdForUpdate}로 하나씩 잠그고 상태를 다시 확인해야 한다.
     */
    @Query("select o.id from Order o where o.memberId = :memberId and o.status = :status order by o.id")
    List<Long> findIdsByMemberIdAndStatus(long memberId, OrderStatus status);

    /** 취소할 주문을 찾을 때 쓴다. 다른 회원의 주문은 찾지 않는다. */
    @Query("select o.id from Order o where o.memberId = :memberId and o.orderNumber = :orderNumber")
    Optional<Long> findIdByMemberIdAndOrderNumber(long memberId, String orderNumber);

    /** 관리자가 처리할 주문을 찾을 때 쓴다. */
    @Query("select o.id from Order o where o.orderNumber = :orderNumber")
    Optional<Long> findIdByOrderNumber(String orderNumber);

    /** 만료 시각이 지난 주문을 오래된 순서로 찾는다. */
    @Query("select o.id from Order o where o.status = :status and o.expiresAt <= :now order by o.expiresAt")
    List<Long> findIdsToExpire(OrderStatus status, Instant now, Limit limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(long id);
}
