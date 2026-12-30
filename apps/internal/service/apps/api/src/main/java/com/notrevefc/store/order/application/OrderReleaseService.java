package com.notrevefc.store.order.application;

import java.time.Instant;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderErrorCode;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 결제하지 않은 주문을 끝내고 선점한 재고를 푼다. 주문을 잠근 뒤 상태를 확인해 한 번만 풀리게 한다. */
@Service
public class OrderReleaseService {

    private final OrderRepository orders;
    private final Inventory inventory;

    OrderReleaseService(OrderRepository orders, Inventory inventory) {
        this.orders = orders;
        this.inventory = inventory;
    }

    @Transactional
    public Order cancel(long memberId, String orderNumber) {
        Order order = orders.findIdByMemberIdAndOrderNumber(memberId, orderNumber)
                .flatMap(orders::findByIdForUpdate)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException(OrderErrorCode.ORDER_NOT_CANCELLABLE);
        }
        release(order, OrderStatus.CANCELLED, "고객 취소", memberId);
        return order;
    }

    /** @return 이미 끝난 주문이거나 결제할 시간이 남았으면 {@code false} */
    @Transactional
    public boolean expire(long orderId, Instant now) {
        Order order = orders.findByIdForUpdate(orderId).orElseThrow();
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || order.getExpiresAt().isAfter(now)) {
            return false;
        }
        release(order, OrderStatus.EXPIRED, "결제 시간 초과", null);
        return true;
    }

    private void release(Order order, OrderStatus next, String reason, Long memberId) {
        order.changeStatus(next, reason, memberId);
        inventory.release(order.getId(), order.quantities(), reason);
    }
}
