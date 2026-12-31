package com.notrevefc.store.order.web;

import java.util.List;

import com.notrevefc.store.catalog.ItemQuote;
import com.notrevefc.store.catalog.ItemSelection;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.order.application.CheckoutService;
import com.notrevefc.store.order.application.CheckoutService.Checkout;
import com.notrevefc.store.order.application.CheckoutService.CheckoutItem;
import com.notrevefc.store.order.application.CheckoutService.ItemStatus;
import com.notrevefc.store.order.web.OrderResponse.OrderBadgeResponse;
import com.notrevefc.store.order.web.OrderResponse.OrderMarkingResponse;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/checkout")
class CheckoutController {

    private final CheckoutService checkoutService;

    CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @GetMapping
    CheckoutResponse get(@AuthenticationPrincipal LoginMember loginMember, @RequestParam long addressId) {
        return CheckoutResponse.from(checkoutService.get(loginMember.id(), addressId));
    }

    /**
     * @param itemsAmount 판매하지 않는 항목을 뺀 합
     * @param customised 주문할 때 취소 불가에 동의해야 하는지
     */
    record CheckoutResponse(List<CheckoutItemResponse> items, int itemsAmount, int shippingFee, int totalAmount,
            boolean customised, boolean orderable) {

        private static CheckoutResponse from(Checkout checkout) {
            return new CheckoutResponse(checkout.items().stream().map(CheckoutItemResponse::from).toList(),
                    checkout.itemsAmount(), checkout.shippingFee(), checkout.totalAmount(), checkout.customised(),
                    checkout.orderable());
        }
    }

    record CheckoutItemResponse(long cartItemId, String productName, String size,
            @Nullable OrderMarkingResponse marking, @Nullable OrderBadgeResponse badge, int quantity, int amount,
            ItemStatus status) {

        private static CheckoutItemResponse from(CheckoutItem item) {
            ItemSelection selection = item.line().selection();
            ItemQuote quote = item.quote();
            return new CheckoutItemResponse(item.line().id(), quote.productName(), quote.size(),
                    selection.marking() == null ? null : new OrderMarkingResponse(selection.marking().name(),
                            selection.marking().number(), quote.markingPrice()),
                    selection.badgeId() == null ? null : new OrderBadgeResponse(quote.badgeName(), quote.badgePrice()),
                    item.line().quantity(), item.amount(), item.status());
        }
    }
}
