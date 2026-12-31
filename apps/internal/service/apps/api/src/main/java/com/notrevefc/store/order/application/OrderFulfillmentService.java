package com.notrevefc.store.order.application;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.order.OrderShipped;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderErrorCode;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.shipping.Shipping;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 결제된 주문을 관리자가 배송 완료까지 처리한다. 주문을 잠근 뒤 상태를 확인해 한 번만 바뀌게 한다. */
@Service
public class OrderFulfillmentService {

    private final OrderRepository orders;
    private final Shipping shipping;
    private final ApplicationEventPublisher events;

    OrderFulfillmentService(OrderRepository orders, Shipping shipping, ApplicationEventPublisher events) {
        this.orders = orders;
        this.shipping = shipping;
        this.events = events;
    }

    @Transactional
    public void prepare(long adminId, String orderNumber) {
        change(lock(orderNumber), OrderStatus.PREPARING, "Preparing", adminId);
    }

    /** 마킹이나 배지가 있는 주문만 할 수 있다. */
    @Transactional
    public void startMarking(long adminId, String orderNumber) {
        change(lock(orderNumber), OrderStatus.MARKING, "Customising", adminId);
    }

    /** 마킹이나 배지가 있는 주문은 마킹 제작을 거쳐야 한다. */
    @Transactional
    public void ship(long adminId, String orderNumber, String carrier, String trackingNumber) {
        Order order = lock(orderNumber);
        change(order, OrderStatus.SHIPPED, "Shipped", adminId);
        shipping.ship(order.getId(), carrier, trackingNumber);
        events.publishEvent(new OrderShipped(order.info(), carrier, trackingNumber));
    }

    @Transactional
    public void deliver(long adminId, String orderNumber) {
        Order order = lock(orderNumber);
        change(order, OrderStatus.DELIVERED, "Delivered", adminId);
        shipping.deliver(order.getId());
    }

    private Order lock(String orderNumber) {
        return orders.findIdByOrderNumber(orderNumber)
                .flatMap(orders::findByIdForUpdate)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
    }

    private static void change(Order order, OrderStatus next, String reason, long adminId) {
        if (!order.canChangeTo(next)) {
            throw new BusinessException(OrderErrorCode.ORDER_STATUS_NOT_CHANGEABLE);
        }
        order.changeStatus(next, reason, adminId);
    }
}
