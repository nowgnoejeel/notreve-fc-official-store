package com.notrevefc.store.cart.web;

import java.util.List;

import com.notrevefc.store.cart.CartLine;
import com.notrevefc.store.cart.application.CartService;
import com.notrevefc.store.cart.application.CartService.CartView;
import com.notrevefc.store.cart.application.CartService.QuotedLine;
import com.notrevefc.store.cart.domain.CartItem;
import com.notrevefc.store.catalog.ItemQuote;
import com.notrevefc.store.catalog.Marking;
import com.notrevefc.store.catalog.MarkingChoice;
import com.notrevefc.store.member.LoginMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
class CartController {

    private final CartService cartService;

    CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    CartResponse get(@AuthenticationPrincipal LoginMember loginMember) {
        return CartResponse.from(cartService.get(loginMember.id()));
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    CartResponse add(@AuthenticationPrincipal LoginMember loginMember, @Valid @RequestBody CartItemAddRequest request) {
        return CartResponse.from(cartService.add(loginMember.id(), request.variantId(), request.marking(),
                request.badgeId(), request.quantity()));
    }

    @PutMapping("/items/{id}")
    CartResponse changeQuantity(@AuthenticationPrincipal LoginMember loginMember, @PathVariable long id,
            @Valid @RequestBody QuantityRequest request) {
        return CartResponse.from(cartService.changeQuantity(loginMember.id(), id, request.quantity()));
    }

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal LoginMember loginMember, @PathVariable long id) {
        cartService.delete(loginMember.id(), id);
    }

    /** @param marking 이름과 번호를 마킹하지 않으면 {@code null} */
    record CartItemAddRequest(
            @NotNull(message = "Please choose a size.")
            Long variantId,

            @NotNull(message = "Please enter a quantity.")
            @Min(value = 1, message = "Quantity must be at least 1.")
            @Max(value = CartItem.MAX_QUANTITY, message = "Quantity must be {value} or less.")
            Integer quantity,

            @Valid
            MarkingChoice marking,

            Long badgeId) {
    }

    record QuantityRequest(
            @NotNull(message = "Please enter a quantity.")
            @Min(value = 1, message = "Quantity must be at least 1.")
            @Max(value = CartItem.MAX_QUANTITY, message = "Quantity must be {value} or less.")
            Integer quantity) {
    }

    /** @param itemsAmount 지금 살 수 있는 항목의 합. 배송비는 포함하지 않는다. */
    record CartResponse(List<CartItemResponse> items, int itemsAmount) {

        private static CartResponse from(CartView cart) {
            return new CartResponse(cart.lines().stream().map(CartItemResponse::from).toList(), cart.itemsAmount());
        }
    }

    record CartItemResponse(long id, long productId, String productName, @Nullable String imageUrl, long variantId,
            String size, int price, @Nullable Integer salePrice, @Nullable CartMarkingResponse marking,
            @Nullable CartBadgeResponse badge, int quantity, int amount, boolean onSale) {

        private static CartItemResponse from(QuotedLine quotedLine) {
            CartLine line = quotedLine.line();
            ItemQuote quote = quotedLine.quote();
            Marking marking = line.selection().marking();
            Long badgeId = line.selection().badgeId();
            return new CartItemResponse(line.id(), quote.productId(), quote.productName(), quote.imageUrl(),
                    line.selection().variantId(), quote.size(), quote.price(), quote.salePrice(),
                    marking == null ? null : new CartMarkingResponse(marking.playerId(), marking.name(),
                            marking.number(), quote.markingPrice()),
                    badgeId == null ? null : new CartBadgeResponse(badgeId, quote.badgeName(), quote.badgePrice()),
                    line.quantity(), quotedLine.amount(), quote.onSale());
        }
    }

    record CartMarkingResponse(@Nullable Long playerId, String name, int number, int price) {
    }

    /** @param name 담은 뒤 배지가 삭제됐으면 {@code null} */
    record CartBadgeResponse(long id, @Nullable String name, int price) {
    }
}
