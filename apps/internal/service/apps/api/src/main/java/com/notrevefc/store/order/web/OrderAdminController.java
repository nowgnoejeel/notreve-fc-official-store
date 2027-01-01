package com.notrevefc.store.order.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.order.application.OrderCancelService;
import com.notrevefc.store.order.application.OrderFulfillmentService;
import com.notrevefc.store.order.application.OrderQueryService;
import com.notrevefc.store.order.application.OrderQueryService.ListedOrder;
import com.notrevefc.store.order.application.OrderQueryService.OrderHistory;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.order.domain.OrderStatusChange;
import com.notrevefc.store.payment.PaymentSummary;
import com.notrevefc.store.shipping.ShipmentSummary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/orders")
class OrderAdminController {

    private final OrderQueryService orderQueryService;
    private final OrderFulfillmentService orderFulfillmentService;
    private final OrderCancelService orderCancelService;
    private final OrderImages orderImages;

    OrderAdminController(OrderQueryService orderQueryService, OrderFulfillmentService orderFulfillmentService,
            OrderCancelService orderCancelService, OrderImages orderImages) {
        this.orderQueryService = orderQueryService;
        this.orderFulfillmentService = orderFulfillmentService;
        this.orderCancelService = orderCancelService;
        this.orderImages = orderImages;
    }

    @GetMapping
    PageResponse<AdminOrderSummaryResponse> list(@ParameterObject @Valid OrderFilter filter,
            @ParameterObject @Valid PageQuery page) {
        Page<ListedOrder> orders = orderQueryService.listAll(filter.status(), filter.orderNumber(), filter.orderId(),
                page);
        Map<Long, String> imageUrls = orderImages.of(orders);
        return PageResponse.of(orders, listed -> AdminOrderSummaryResponse.from(listed, imageUrls));
    }

    @GetMapping("/{orderNumber}")
    AdminOrderResponse get(@PathVariable String orderNumber) {
        OrderHistory history = orderQueryService.getWithHistory(orderNumber);
        return AdminOrderResponse.from(history, orderImages.of(history.order()));
    }

    @PostMapping("/{orderNumber}/prepare")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void prepare(@AuthenticationPrincipal LoginMember admin, @PathVariable String orderNumber) {
        orderFulfillmentService.prepare(admin.id(), orderNumber);
    }

    /** 마킹이나 배지가 있는 주문만 할 수 있다. */
    @PostMapping("/{orderNumber}/start-marking")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void startMarking(@AuthenticationPrincipal LoginMember admin, @PathVariable String orderNumber) {
        orderFulfillmentService.startMarking(admin.id(), orderNumber);
    }

    /** 마킹이나 배지가 있는 주문은 마킹 제작을 거쳐야 한다. */
    @PostMapping("/{orderNumber}/ship")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void ship(@AuthenticationPrincipal LoginMember admin, @PathVariable String orderNumber,
            @Valid @RequestBody ShipOrderRequest request) {
        orderFulfillmentService.ship(admin.id(), orderNumber, request.carrier(), request.trackingNumber());
    }

    @PostMapping("/{orderNumber}/deliver")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deliver(@AuthenticationPrincipal LoginMember admin, @PathVariable String orderNumber) {
        orderFulfillmentService.deliver(admin.id(), orderNumber);
    }

    /** 결제된 주문을 발송 전까지 취소하고 전액 환불한다. 적은 사유는 고객에게 그대로 보인다. */
    @PostMapping("/{orderNumber}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@AuthenticationPrincipal LoginMember admin, @PathVariable String orderNumber,
            @Valid @RequestBody AdminCancelOrderRequest request) {
        orderCancelService.cancelByAdmin(admin.id(), orderNumber, request.reason(), request.restock());
    }

    /** @param restock 재고를 되돌릴지. 마킹 제작 중이면 되돌려도 마킹이나 배지가 있는 상품은 뺀다. */
    record AdminCancelOrderRequest(
            @NotBlank(message = "Please enter a cancellation reason.")
            @Size(max = 200, message = "Cancellation reason must be 200 characters or fewer.")
            String reason,
            @NotNull(message = "Please choose whether to return the items to stock.")
            Boolean restock) {

        AdminCancelOrderRequest {
            reason = reason == null ? null : reason.strip();
        }
    }

    record ShipOrderRequest(
            @NotBlank(message = "Please enter the carrier.")
            @Size(max = 50, message = "Carrier must be 50 characters or fewer.")
            String carrier,
            @NotNull(message = "Please enter the tracking number.")
            @Pattern(regexp = "[A-Za-z0-9-]{1,50}",
                    message = "Tracking number must be up to 50 letters, numbers or hyphens.")
            String trackingNumber) {

        ShipOrderRequest {
            carrier = carrier == null ? null : carrier.strip();
            trackingNumber = trackingNumber == null ? null : trackingNumber.strip();
        }
    }

    /** @param orderNumber 전체가 일치하는 주문만 찾는다. */
    record OrderFilter(OrderStatus status, String orderNumber, Long orderId) {

        OrderFilter {
            orderNumber = orderNumber == null || orderNumber.isBlank() ? null : orderNumber.strip();
        }
    }

    record AdminOrderSummaryResponse(@JsonUnwrapped OrderSummaryResponse summary, long orderId, long memberId,
            String recipient) {

        private static AdminOrderSummaryResponse from(ListedOrder listed, Map<Long, String> imageUrls) {
            return new AdminOrderSummaryResponse(OrderSummaryResponse.from(listed, imageUrls),
                    listed.order().getId(), listed.order().getMemberId(),
                    listed.order().getAddress().recipient());
        }
    }

    /**
     * @param customisationAgreedAt 마킹이나 배지가 없으면 {@code null}
     * @param statusChanges 오래된 순
     * @param payment 결제를 요청한 적이 없으면 {@code null}
     * @param shipment 발송하지 않았으면 {@code null}
     */
    record AdminOrderResponse(@JsonUnwrapped OrderResponse order, long memberId,
            @Nullable Instant customisationAgreedAt, List<OrderStatusChangeResponse> statusChanges,
            @Nullable PaymentSummary payment, @Nullable ShipmentSummary shipment) {

        private static AdminOrderResponse from(OrderHistory history, Map<Long, String> imageUrls) {
            Order order = history.order();
            return new AdminOrderResponse(OrderResponse.from(order, imageUrls), order.getMemberId(),
                    order.getCustomisationAgreedAt(),
                    history.statusChanges().stream().map(OrderStatusChangeResponse::from).toList(), history.payment(),
                    history.shipment());
        }
    }

    /**
     * @param from 주문을 만들 때는 {@code null}
     * @param reason 주문을 만들 때는 {@code null}
     * @param memberId 시스템이 바꿨으면 {@code null}
     */
    record OrderStatusChangeResponse(@Nullable OrderStatus from, OrderStatus to, @Nullable String reason,
            @Nullable Long memberId, Instant createdAt) {

        private static OrderStatusChangeResponse from(OrderStatusChange change) {
            return new OrderStatusChangeResponse(change.getFromStatus(), change.getToStatus(), change.getReason(),
                    change.getMemberId(), change.getCreatedAt());
        }
    }
}
