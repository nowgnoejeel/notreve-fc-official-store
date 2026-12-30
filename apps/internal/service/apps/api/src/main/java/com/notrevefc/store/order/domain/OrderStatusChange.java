package com.notrevefc.store.order.domain;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 주문 상태가 바뀐 이력. 저장한 뒤에는 고치지 않는다. */
@Entity
public class OrderStatusChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private OrderStatus toStatus;

    private String reason;

    private Long memberId;

    private Instant createdAt;

    protected OrderStatusChange() {
    }

    /**
     * @param from 주문을 만들 때는 {@code null}
     * @param reason 주문을 만들 때는 {@code null}
     * @param memberId 시스템이 바꿨으면 {@code null}
     */
    OrderStatusChange(Order order, OrderStatus from, OrderStatus to, String reason, Long memberId) {
        this.order = order;
        this.fromStatus = from;
        this.toStatus = to;
        this.reason = reason;
        this.memberId = memberId;
        this.createdAt = Instant.now();
    }

    public OrderStatus getFromStatus() {
        return fromStatus;
    }

    public OrderStatus getToStatus() {
        return toStatus;
    }

    public String getReason() {
        return reason;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
