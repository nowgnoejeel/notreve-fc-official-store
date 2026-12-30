package com.notrevefc.store.order.application;

import java.time.Instant;
import java.util.Optional;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderErrorCode;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.payment.Payments;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OrderPaymentService {

    private final OrderRepository orders;
    private final OrderQueryService orderQueryService;
    private final Payments payments;
    private final TransactionTemplate transaction;

    OrderPaymentService(OrderRepository orders, OrderQueryService orderQueryService, Payments payments,
            TransactionTemplate transaction) {
        this.orders = orders;
        this.orderQueryService = orderQueryService;
        this.payments = payments;
        this.transaction = transaction;
    }

    /**
     * 결제하고 결과가 반영된 주문을 반환한다. 결과를 모르면 결제 확인 중인 주문을 반환한다.
     * 이미 결제를 요청한 주문은 다시 결제하지 않는다.
     */
    @Transactional(propagation = Propagation.NEVER)
    public Order pay(long memberId, String orderNumber, String cardToken) {
        // 결제사를 호출하기 전에 결제 기록을 커밋해, 서버가 꺼져도 결제한 사실을 잃지 않는다.
        Optional<Long> paymentId = transaction.execute(status -> request(memberId, orderNumber));
        paymentId.ifPresent(id -> payments.approve(id, cardToken));
        return orderQueryService.get(memberId, orderNumber);
    }

    /** @return 새로 만든 결제 ID. 이미 결제를 요청했으면 비어 있다. */
    private Optional<Long> request(long memberId, String orderNumber) {
        Order order = orders.findIdByMemberIdAndOrderNumber(memberId, orderNumber)
                .flatMap(orders::findByIdForUpdate)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
        if (order.getStatus() == OrderStatus.PAYMENT_CONFIRMING || order.getStatus() == OrderStatus.PAID) {
            return Optional.empty();
        }
        // 만료 작업이 아직 처리하지 않았어도 시간이 지난 주문은 결제할 수 없다.
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || !order.getExpiresAt().isAfter(Instant.now())) {
            throw new BusinessException(OrderErrorCode.ORDER_NOT_PAYABLE);
        }
        order.changeStatus(OrderStatus.PAYMENT_CONFIRMING, "결제 요청", memberId);
        return Optional.of(payments.request(order.getId(), memberId, order.getTotalAmount()));
    }
}
