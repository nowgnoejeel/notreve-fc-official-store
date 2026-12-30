package com.notrevefc.store.order.application;

import com.notrevefc.store.cart.Cart;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.payment.PaymentApproved;
import com.notrevefc.store.payment.PaymentRejected;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 결제 결과를 주문에 반영한다. 결제와 함께 저장되거나 되돌아가도록 결제를 잠근 트랜잭션에서 실행한다.
 * 교착되지 않도록 결제 다음에 장바구니, 주문, 재고 순서로 잠근다.
 */
@Component
class PaymentResultListener {

    private final OrderRepository orders;
    private final Cart cart;
    private final Inventory inventory;

    PaymentResultListener(OrderRepository orders, Cart cart, Inventory inventory) {
        this.orders = orders;
        this.cart = cart;
        this.inventory = inventory;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(PaymentApproved event) {
        // 뺄 항목은 주문을 읽어야 알 수 있으므로 장바구니를 먼저 잠가 순서를 지킨다.
        cart.lockLines(event.memberId());
        Order order = orders.findByIdForUpdate(event.orderId()).orElseThrow();
        order.changeStatus(OrderStatus.PAID, "결제 완료", null);
        cart.removeOrdered(event.memberId(), order.cartItemQuantities());
        inventory.sell(order.getId(), order.quantities());
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(PaymentRejected event) {
        Order order = orders.findByIdForUpdate(event.orderId()).orElseThrow();
        order.changeStatus(OrderStatus.PAYMENT_FAILED, event.reason(), null);
        inventory.release(order.getId(), order.quantities(), event.reason());
    }
}
