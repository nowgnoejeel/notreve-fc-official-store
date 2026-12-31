package com.notrevefc.store.order.web;

import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.order.application.OrderCancelService;
import com.notrevefc.store.order.application.OrderPaymentService;
import com.notrevefc.store.order.application.OrderQueryService;
import com.notrevefc.store.order.application.OrderService;
import com.notrevefc.store.order.application.OrderService.CreatedOrder;
import com.notrevefc.store.order.application.OrderService.NewOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
class OrderController {

    private final OrderService orderService;
    private final OrderPaymentService orderPaymentService;
    private final OrderCancelService orderCancelService;
    private final OrderQueryService orderQueryService;

    OrderController(OrderService orderService, OrderPaymentService orderPaymentService,
            OrderCancelService orderCancelService, OrderQueryService orderQueryService) {
        this.orderService = orderService;
        this.orderPaymentService = orderPaymentService;
        this.orderCancelService = orderCancelService;
        this.orderQueryService = orderQueryService;
    }

    /** 새로 만들면 201, 같은 키로 만든 주문이 있으면 그 주문을 200으로 응답한다. */
    @PostMapping
    ResponseEntity<OrderResponse> create(@AuthenticationPrincipal LoginMember loginMember,
            @RequestHeader(IdempotencyKey.HEADER) IdempotencyKey idempotencyKey,
            @Valid @RequestBody OrderRequest request) {
        CreatedOrder result = orderService.create(loginMember.id(), idempotencyKey.value(), request.toNewOrder());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(OrderResponse.from(result.order()));
    }

    @GetMapping
    PageResponse<OrderSummaryResponse> list(@AuthenticationPrincipal LoginMember loginMember,
            @ParameterObject @Valid PageQuery page) {
        return PageResponse.of(orderQueryService.list(loginMember.id(), page), OrderSummaryResponse::from);
    }

    @GetMapping("/{orderNumber}")
    OrderResponse get(@AuthenticationPrincipal LoginMember loginMember, @PathVariable String orderNumber) {
        return OrderResponse.from(orderQueryService.get(loginMember.id(), orderNumber));
    }

    /** 거절돼도 200으로 응답하고 결과는 주문 상태로 알린다. 이미 결제를 요청한 주문은 다시 결제하지 않는다. */
    @PostMapping("/{orderNumber}/payment")
    OrderResponse pay(@AuthenticationPrincipal LoginMember loginMember, @PathVariable String orderNumber,
            @Valid @RequestBody PaymentRequest request) {
        return OrderResponse.from(orderPaymentService.pay(loginMember.id(), orderNumber, request.cardToken()));
    }

    /** 마킹이나 배지가 있으면 결제하기 전에만, 없으면 발송하기 전까지 취소할 수 있다. */
    @PostMapping("/{orderNumber}/cancel")
    OrderResponse cancel(@AuthenticationPrincipal LoginMember loginMember, @PathVariable String orderNumber) {
        return OrderResponse.from(orderCancelService.cancel(loginMember.id(), orderNumber));
    }

    /**
     * @param expectedTotal 고객이 화면에서 본 총액
     * @param customisationAgreed 보내지 않으면 동의하지 않은 것으로 본다.
     */
    record OrderRequest(
            @NotNull(message = "Please choose a delivery address.")
            Long addressId,

            @NotNull(message = "Please provide the total shown at checkout.")
            Integer expectedTotal,

            Boolean customisationAgreed) {

        private NewOrder toNewOrder() {
            return new NewOrder(addressId, expectedTotal, Boolean.TRUE.equals(customisationAgreed));
        }
    }

    /** @param cardToken 카드 번호 대신 받는 테스트용 토큰 */
    record PaymentRequest(
            @NotNull(message = "Please choose a card.")
            @Pattern(regexp = "tok_[a-z_]{1,40}", message = "Invalid card token.")
            String cardToken) {
    }
}
