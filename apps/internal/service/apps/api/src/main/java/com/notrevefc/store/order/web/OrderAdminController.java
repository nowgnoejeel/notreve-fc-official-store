package com.notrevefc.store.order.web;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import com.notrevefc.store.member.LoginMember;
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
import org.springdoc.core.annotations.ParameterObject;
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

    OrderAdminController(OrderQueryService orderQueryService, OrderFulfillmentService orderFulfillmentService) {
        this.orderQueryService = orderQueryService;
        this.orderFulfillmentService = orderFulfillmentService;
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

    record ShipOrderRequest(
            @NotBlank(message = "택배사를 입력해 주세요.")
            @Size(max = 50, message = "택배사는 50자 이내로 입력해 주세요.")
            String carrier,
            @NotNull(message = "송장번호를 입력해 주세요.")
            @Pattern(regexp = "[A-Za-z0-9-]{1,50}", message = "송장번호는 영문, 숫자, 하이픈 50자 이내로 입력해 주세요.")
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
     * @param shipment 발송하지 않았으면 {@code null}
     */
    record AdminOrderResponse(@JsonUnwrapped OrderResponse order, long memberId, Instant customisationAgreedAt,
            List<OrderStatusChangeResponse> statusChanges, PaymentSummary payment, ShipmentSummary shipment) {

        private static AdminOrderResponse from(OrderHistory history) {
            Order order = history.order();
            return new AdminOrderResponse(OrderResponse.from(order), order.getMemberId(),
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
    record OrderStatusChangeResponse(OrderStatus from, OrderStatus to, String reason, Long memberId,
            Instant createdAt) {

        private static OrderStatusChangeResponse from(OrderStatusChange change) {
            return new OrderStatusChangeResponse(change.getFromStatus(), change.getToStatus(), change.getReason(),
                    change.getMemberId(), change.getCreatedAt());
        }
    }
}
