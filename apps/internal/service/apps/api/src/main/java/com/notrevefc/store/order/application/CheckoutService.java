package com.notrevefc.store.order.application;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.notrevefc.store.cart.Cart;
import com.notrevefc.store.cart.CartLine;
import com.notrevefc.store.catalog.Catalog;
import com.notrevefc.store.catalog.ItemQuote;
import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.member.AddressBook;
import com.notrevefc.store.order.domain.OrderErrorCode;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.order.domain.ShippingRegion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 주문하기 전에 금액과 살 수 없는 항목을 보여준다. 아무것도 잠그지 않으므로 주문할 때 다시 확인한다. */
@Service
public class CheckoutService {

    private final OrderRepository orders;
    private final Cart cart;
    private final Catalog catalog;
    private final AddressBook addressBook;
    private final Inventory inventory;

    CheckoutService(OrderRepository orders, Cart cart, Catalog catalog, AddressBook addressBook, Inventory inventory) {
        this.orders = orders;
        this.cart = cart;
        this.catalog = catalog;
        this.addressBook = addressBook;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public Checkout get(long memberId, long addressId) {
        List<CartLine> lines = cart.lines(memberId);
        if (lines.isEmpty()) {
            throw new BusinessException(OrderErrorCode.CART_EMPTY);
        }
        int shippingFee = ShippingRegion.of(addressBook.get(memberId, addressId).countryCode()).fee();
        List<ItemQuote> quotes = catalog.quote(lines.stream().map(CartLine::selection).toList());

        // 마킹이나 배지만 다른 항목은 같은 재고를 쓰므로 수량을 합쳐 비교한다.
        Map<Long, Integer> wanted = new HashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            if (quotes.get(i).onSale()) {
                wanted.merge(lines.get(i).selection().variantId(), lines.get(i).quantity(), Integer::sum);
            }
        }
        Map<Long, Integer> available = available(memberId, wanted);
        return new Checkout(IntStream.range(0, lines.size())
                .mapToObj(i -> new CheckoutItem(lines.get(i), quotes.get(i),
                        status(lines.get(i).selection().variantId(), quotes.get(i), wanted, available)))
                .toList(), shippingFee);
    }

    /** 주문하면 내 결제 대기 주문이 취소되므로, 그 주문이 선점한 수량도 살 수 있는 것으로 본다. */
    private Map<Long, Integer> available(long memberId, Map<Long, Integer> wanted) {
        Map<Long, Integer> available = new HashMap<>();
        inventory.levels(wanted.keySet()).forEach((variantId, level) -> available.put(variantId, level.available()));
        orders.findByMemberIdAndStatus(memberId, OrderStatus.PENDING_PAYMENT)
                .forEach(order -> order.quantities().forEach(
                        (variantId, quantity) -> available.merge(variantId, quantity, Integer::sum)));
        return available;
    }

    private static ItemStatus status(long variantId, ItemQuote quote, Map<Long, Integer> wanted,
            Map<Long, Integer> available) {
        if (!quote.onSale()) {
            return ItemStatus.NOT_ON_SALE;
        }
        return wanted.get(variantId) <= available.get(variantId) ? ItemStatus.ORDERABLE : ItemStatus.OUT_OF_STOCK;
    }

    public enum ItemStatus {
        ORDERABLE,
        OUT_OF_STOCK,
        NOT_ON_SALE
    }

    public record Checkout(List<CheckoutItem> items, int shippingFee) {

        /** 품절 항목은 더하고, 판매하지 않는 항목은 뺀다. */
        public int itemsAmount() {
            return items.stream().filter(item -> item.status() != ItemStatus.NOT_ON_SALE)
                    .mapToInt(CheckoutItem::amount).sum();
        }

        public int totalAmount() {
            return itemsAmount() + shippingFee;
        }

        /** 마킹이나 배지가 있어 취소 불가에 동의해야 하는지. */
        public boolean customised() {
            return items.stream().map(item -> item.line().selection())
                    .anyMatch(selection -> selection.marking() != null || selection.badgeId() != null);
        }

        public boolean orderable() {
            return items.stream().allMatch(item -> item.status() == ItemStatus.ORDERABLE);
        }
    }

    public record CheckoutItem(CartLine line, ItemQuote quote, ItemStatus status) {

        public int amount() {
            return quote.unitAmount() * line.quantity();
        }
    }
}
