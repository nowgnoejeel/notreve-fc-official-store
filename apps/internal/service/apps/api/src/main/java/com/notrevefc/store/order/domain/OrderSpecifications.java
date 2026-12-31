package com.notrevefc.store.order.domain;

import org.springframework.data.jpa.domain.Specification;

/** 관리자 주문 목록의 조건. */
public final class OrderSpecifications {

    private OrderSpecifications() {
    }

    public static Specification<Order> hasId(long id) {
        return (order, query, builder) -> builder.equal(order.get("id"), id);
    }

    public static Specification<Order> hasStatus(OrderStatus status) {
        return (order, query, builder) -> builder.equal(order.get("status"), status);
    }

    public static Specification<Order> hasOrderNumber(String orderNumber) {
        return (order, query, builder) -> builder.equal(order.get("orderNumber"), orderNumber);
    }
}
