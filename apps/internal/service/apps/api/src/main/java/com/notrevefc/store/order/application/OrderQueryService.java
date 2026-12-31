package com.notrevefc.store.order.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderErrorCode;
import com.notrevefc.store.order.domain.OrderItemSummary;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderSpecifications;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.order.domain.OrderStatusChange;
import com.notrevefc.store.payment.PaymentSummary;
import com.notrevefc.store.payment.Payments;
import com.notrevefc.store.shipping.ShipmentSummary;
import com.notrevefc.store.shipping.Shipping;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 고객의 주문 내역과 관리자의 주문 조회. 목록은 최신순이다. */
@Service
public class OrderQueryService {

    private static final Sort LATEST = Sort.by("id").descending();

    private final OrderRepository orders;
    private final Payments payments;
    private final Shipping shipping;

    OrderQueryService(OrderRepository orders, Payments payments, Shipping shipping) {
        this.orders = orders;
        this.payments = payments;
        this.shipping = shipping;
    }

    @Transactional(readOnly = true)
    public Page<ListedOrder> list(long memberId, PageQuery page) {
        return withItemSummaries(orders.findByMemberId(memberId, page.toPageable(LATEST)));
    }

    /** 다른 회원의 주문은 존재 여부를 알리지 않고 없는 주문으로 다룬다. */
    @Transactional(readOnly = true)
    public Order get(long memberId, String orderNumber) {
        return orders.findByMemberIdAndOrderNumber(memberId, orderNumber)
                .orElseThrow(OrderQueryService::orderNotFound);
    }

    /**
     * @param status 거르지 않으면 {@code null}
     * @param orderNumber 거르지 않으면 {@code null}
     * @param orderId 거르지 않으면 {@code null}
     */
    @Transactional(readOnly = true)
    public Page<ListedOrder> listAll(OrderStatus status, String orderNumber, Long orderId, PageQuery page) {
        List<Specification<Order>> conditions = new ArrayList<>();
        if (status != null) {
            conditions.add(OrderSpecifications.hasStatus(status));
        }
        if (orderNumber != null) {
            conditions.add(OrderSpecifications.hasOrderNumber(orderNumber));
        }
        if (orderId != null) {
            conditions.add(OrderSpecifications.hasId(orderId));
        }
        return withItemSummaries(orders.findAll(Specification.allOf(conditions), page.toPageable(LATEST)));
    }

    @Transactional(readOnly = true)
    public OrderHistory getWithHistory(String orderNumber) {
        Order order = orders.findByOrderNumber(orderNumber).orElseThrow(OrderQueryService::orderNotFound);
        return new OrderHistory(order, order.getStatusChanges(), payments.find(order.getId()).orElse(null),
                shipping.find(order.getId()).orElse(null));
    }

    /** 항목은 주문마다 조회하지 않고 한 번에 요약해 가져온다. */
    private Page<ListedOrder> withItemSummaries(Page<Order> found) {
        Map<Long, OrderItemSummary> summaries = orders.summarizeItems(found.map(Order::getId).getContent()).stream()
                .collect(Collectors.toMap(OrderItemSummary::orderId, Function.identity()));
        return found.map(order -> new ListedOrder(order, summaries.get(order.getId())));
    }

    private static BusinessException orderNotFound() {
        return new BusinessException(OrderErrorCode.ORDER_NOT_FOUND);
    }

    public record ListedOrder(Order order, OrderItemSummary items) {
    }

    /**
     * @param statusChanges 오래된 순
     * @param payment 결제를 요청한 적이 없으면 {@code null}
     * @param shipment 발송하지 않았으면 {@code null}
     */
    public record OrderHistory(Order order, List<OrderStatusChange> statusChanges, PaymentSummary payment,
            ShipmentSummary shipment) {
    }
}
