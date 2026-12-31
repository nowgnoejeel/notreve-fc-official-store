package com.notrevefc.store.order.application;

import java.util.Map;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.order.OrderCancelled;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderErrorCode;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.payment.Payments;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 고객과 관리자의 주문 취소. 결제된 주문은 전액 환불을 등록하고 재고를 되돌린다.
 *
 * <p>결제 결과를 반영할 때와 달리 주문을 결제보다 먼저 잠근다. 결제된 주문의 결제는 이미 승인으로 정해져,
 * 그 결제를 잠근 쪽이 주문을 잠그지 않으므로 교착되지 않는다.
 */
@Service
public class OrderCancelService {

    private static final String BY_CUSTOMER = "Cancelled by customer";

    private final OrderRepository orders;
    private final OrderReleaseService orderReleaseService;
    private final Payments payments;
    private final Inventory inventory;
    private final ApplicationEventPublisher events;

    OrderCancelService(OrderRepository orders, OrderReleaseService orderReleaseService, Payments payments,
            Inventory inventory, ApplicationEventPublisher events) {
        this.orders = orders;
        this.orderReleaseService = orderReleaseService;
        this.payments = payments;
        this.inventory = inventory;
        this.events = events;
    }

    /** 결제하기 전에는 모든 주문을, 결제한 뒤에는 마킹과 배지가 없는 주문만 발송 전까지 취소할 수 있다. */
    @Transactional
    public Order cancel(long memberId, String orderNumber) {
        Order order = orders.findIdByMemberIdAndOrderNumber(memberId, orderNumber)
                .flatMap(orders::findByIdForUpdate)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            orderReleaseService.release(order, OrderStatus.CANCELLED, BY_CUSTOMER, memberId);
            return order;
        }
        requirePaidAndNotShipped(order);
        if (order.isCustomised()) {
            throw new BusinessException(OrderErrorCode.CUSTOMISED_ORDER_NOT_CANCELLABLE);
        }
        cancelPaid(order, BY_CUSTOMER, memberId, true);
        return order;
    }

    /**
     * 마킹 주문을 포함해 결제된 주문을 발송 전까지 취소한다.
     *
     * @param restock 재고를 되돌릴지. 되돌려도 이미 마킹했을 수 있는 상품은 뺀다.
     */
    @Transactional
    public void cancelByAdmin(long adminId, String orderNumber, String reason, boolean restock) {
        Order order = orders.findIdByOrderNumber(orderNumber)
                .flatMap(orders::findByIdForUpdate)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
        requirePaidAndNotShipped(order);
        cancelPaid(order, reason, adminId, restock);
    }

    private static void requirePaidAndNotShipped(Order order) {
        switch (order.getStatus()) {
            case PAID, PREPARING, MARKING -> {
                // 취소할 수 있다.
            }
            default -> throw new BusinessException(OrderErrorCode.ORDER_NOT_CANCELLABLE);
        }
    }

    private void cancelPaid(Order order, String reason, long memberId, boolean restock) {
        // 상태를 바꾸면 마킹 제작 중이었는지 알 수 없다.
        Map<Long, Integer> quantities = restock ? order.restockableQuantities() : Map.of();
        order.changeStatus(OrderStatus.CANCELLED, reason, memberId);
        payments.refund(order.getId(), reason);
        if (!quantities.isEmpty()) {
            inventory.restock(order.getId(), quantities, reason);
        }
        events.publishEvent(new OrderCancelled(order.info(), reason));
    }
}
