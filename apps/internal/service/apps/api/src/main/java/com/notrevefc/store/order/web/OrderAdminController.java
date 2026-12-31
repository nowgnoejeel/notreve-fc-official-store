package com.notrevefc.store.order.web;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import com.notrevefc.store.order.application.OrderQueryService;
import com.notrevefc.store.order.application.OrderQueryService.ListedOrder;
import com.notrevefc.store.order.application.OrderQueryService.OrderHistory;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.order.domain.OrderStatusChange;
import com.notrevefc.store.payment.PaymentSummary;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/orders")
class OrderAdminController {

    private final OrderQueryService orderQueryService;

    OrderAdminController(OrderQueryService orderQueryService) {
        this.orderQueryService = orderQueryService;
    }

    @GetMapping
    PageResponse<AdminOrderSummaryResponse> list(@ParameterObject @Valid OrderFilter filter,
            @ParameterObject @Valid PageQuery page) {
        return PageResponse.of(orderQueryService.listAll(filter.status(), filter.orderNumber(), filter.orderId(),
                page), AdminOrderSummaryResponse::from);
    }

    @GetMapping("/{orderNumber}")
    AdminOrderResponse get(@PathVariable String orderNumber) {
        return AdminOrderResponse.from(orderQueryService.getWithHistory(orderNumber));
    }

    /** @param orderNumber 전체가 일치하는 주문만 찾는다. */
    record OrderFilter(OrderStatus status, String orderNumber, Long orderId) {

        OrderFilter {
            orderNumber = orderNumber == null || orderNumber.isBlank() ? null : orderNumber.strip();
        }
    }

    record AdminOrderSummaryResponse(@JsonUnwrapped OrderSummaryResponse summary, long orderId, long memberId) {

        private static AdminOrderSummaryResponse from(ListedOrder listed) {
            return new AdminOrderSummaryResponse(OrderSummaryResponse.from(listed), listed.order().getId(),
                    listed.order().getMemberId());
        }
    }

    /**
     * @param customisationAgreedAt 마킹이나 배지가 없으면 {@code null}
     * @param statusChanges 오래된 순
     * @param payment 결제를 요청한 적이 없으면 {@code null}
     */
    record AdminOrderResponse(@JsonUnwrapped OrderResponse order, long memberId, Instant customisationAgreedAt,
            List<OrderStatusChangeResponse> statusChanges, PaymentSummary payment) {

        private static AdminOrderResponse from(OrderHistory history) {
            Order order = history.order();
            return new AdminOrderResponse(OrderResponse.from(order), order.getMemberId(),
                    order.getCustomisationAgreedAt(),
                    history.statusChanges().stream().map(OrderStatusChangeResponse::from).toList(), history.payment());
        }
    }

    /**
     * @param from 주문을 만들 때는 {@code null}
     * @param reason 주문을 만들 때는 {@code null}
     * @param memberId 시스템이 바꿨으면 {@code null}
     */
    record OrderStatusChangeResponse(OrderStatus from, OrderStatus to, String reason, Long memberId,
            Instant createdAt) {

        private static OrderStatusChangeResponse from(OrderStatusChange change) {
            return new OrderStatusChangeResponse(change.getFromStatus(), change.getToStatus(), change.getReason(),
                    change.getMemberId(), change.getCreatedAt());
        }
    }
}
