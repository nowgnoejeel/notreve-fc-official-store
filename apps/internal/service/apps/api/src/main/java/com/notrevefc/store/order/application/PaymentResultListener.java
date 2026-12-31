package com.notrevefc.store.order.application;

import com.notrevefc.store.cart.Cart;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.order.OrderCancelled;
import com.notrevefc.store.order.OrderPaid;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.payment.PaymentAmountMismatched;
import com.notrevefc.store.payment.PaymentApproved;
import com.notrevefc.store.payment.PaymentRejected;
import com.notrevefc.store.payment.PaymentUnresolved;
import com.notrevefc.store.payment.Payments;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 결제 결과를 주문에 반영한다. 결제와 함께 저장되거나 되돌아가도록 결제를 잠근 트랜잭션에서 실행한다.
 * 교착되지 않도록 결제 다음에 장바구니, 주문, 재고 순서로 잠근다. 장바구니를 잠그기 전에
 * 일반 조회를 하면 그 사이 바뀐 장바구니를 옛 값으로 읽는다.
 */
@Component
class PaymentResultListener {

    private final OrderRepository orders;
    private final Cart cart;
    private final Inventory inventory;
    private final Payments payments;
    private final ApplicationEventPublisher events;

    PaymentResultListener(OrderRepository orders, Cart cart, Inventory inventory, Payments payments,
            ApplicationEventPublisher events) {
        this.orders = orders;
        this.cart = cart;
        this.inventory = inventory;
        this.payments = payments;
        this.events = events;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(PaymentApproved event) {
        // 뺄 항목은 주문을 읽어야 알 수 있으므로 장바구니를 먼저 잠가 순서를 지킨다.
        cart.lockLines(event.memberId());
        Order order = orders.findByIdForUpdate(event.orderId()).orElseThrow();
        if (order.getStatus() == OrderStatus.EXPIRED) {
            // 만료될 때 선점이 풀렸으므로 재고를 다시 확보해야 한다.
            if (!inventory.sellIfAvailable(order.getId(), order.quantities())) {
                order.changeStatus(OrderStatus.CANCELLED, "Out of stock", null);
                payments.refund(order.getId(), "Out of stock");
                events.publishEvent(new OrderCancelled(order.info(), "Out of stock"));
                return;
            }
        } else {
            inventory.sell(order.getId(), order.quantities());
        }
        order.changeStatus(OrderStatus.PAID, "Paid", null);
        cart.removeOrdered(event.memberId(), order.cartItemQuantities());
        events.publishEvent(new OrderPaid(order.info()));
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(PaymentRejected event) {
        release(event.orderId(), OrderStatus.PAYMENT_FAILED, event.reason());
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(PaymentAmountMismatched event) {
        Order order = orders.findByIdForUpdate(event.orderId()).orElseThrow();
        boolean reserved = order.getStatus() != OrderStatus.EXPIRED;
        order.changeStatus(OrderStatus.CANCELLED, "Approved amount mismatch", null);
        if (reserved) {
            inventory.release(order.getId(), order.quantities(), "Approved amount mismatch");
        }
        events.publishEvent(new OrderCancelled(order.info(), "Approved amount mismatch"));
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(PaymentUnresolved event) {
        release(event.orderId(), OrderStatus.EXPIRED, "Payment result not confirmed in time");
    }

    private void release(long orderId, OrderStatus next, String reason) {
        Order order = orders.findByIdForUpdate(orderId).orElseThrow();
        order.changeStatus(next, reason, null);
        inventory.release(order.getId(), order.quantities(), reason);
    }
}
