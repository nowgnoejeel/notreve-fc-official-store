package com.notrevefc.store.order.application;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import com.notrevefc.store.cart.Cart;
import com.notrevefc.store.cart.CartLine;
import com.notrevefc.store.catalog.Catalog;
import com.notrevefc.store.catalog.ItemQuote;
import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.inventory.NotEnoughStockException;
import com.notrevefc.store.member.AddressBook;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderErrorCode;
import com.notrevefc.store.order.domain.OrderItem;
import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 교착되지 않도록 장바구니, 주문, 재고 순서로 잠근다. */
@Service
public class OrderService {

    private static final String REPLACED = "새 주문으로 대체";

    private final OrderRepository orders;
    private final Cart cart;
    private final Catalog catalog;
    private final AddressBook addressBook;
    private final Inventory inventory;

    OrderService(OrderRepository orders, Cart cart, Catalog catalog, AddressBook addressBook, Inventory inventory) {
        this.orders = orders;
        this.cart = cart;
        this.catalog = catalog;
        this.addressBook = addressBook;
        this.inventory = inventory;
    }

    /**
     * 장바구니 전체를 주문하고 재고를 선점한다. 결제를 기다리는 이전 주문은 취소한다.
     * 같은 키로 만든 주문이 있으면 내용이 달라도 그 주문을 반환한다.
     */
    @Transactional
    public CreatedOrder create(long memberId, String idempotencyKey, NewOrder request) {
        // 같은 회원의 주문은 여기서 차례를 기다린다.
        List<CartLine> lines = cart.lockLines(memberId);
        Optional<Order> existing = orders.findByMemberIdAndIdempotencyKey(memberId, idempotencyKey);
        if (existing.isPresent()) {
            return new CreatedOrder(existing.get(), false);
        }
        Order order = newOrder(memberId, idempotencyKey, request, lines);
        List<Order> replaced = lockPendingOrders(memberId);
        orders.save(order);

        Set<Long> variantIds = new HashSet<>(order.quantities().keySet());
        replaced.forEach(previous -> variantIds.addAll(previous.quantities().keySet()));
        inventory.lock(variantIds);
        for (Order previous : replaced) {
            previous.changeStatus(OrderStatus.CANCELLED, REPLACED, memberId);
            inventory.release(previous.getId(), previous.quantities(), REPLACED);
        }
        try {
            inventory.reserve(order.getId(), order.quantities());
        } catch (NotEnoughStockException exception) {
            throw withCartItems(OrderErrorCode.OUT_OF_STOCK, lines,
                    line -> exception.variantIds().contains(line.selection().variantId()));
        }
        return new CreatedOrder(order, true);
    }

    private Order newOrder(long memberId, String idempotencyKey, NewOrder request, List<CartLine> lines) {
        if (lines.isEmpty()) {
            throw new BusinessException(OrderErrorCode.CART_EMPTY);
        }
        AddressDetails address = addressBook.get(memberId, request.addressId());
        List<ItemQuote> quotes = catalog.quote(lines.stream().map(CartLine::selection).toList());
        if (!quotes.stream().allMatch(ItemQuote::onSale)) {
            throw withCartItems(OrderErrorCode.CART_ITEM_NOT_ON_SALE, lines,
                    line -> !quotes.get(lines.indexOf(line)).onSale());
        }
        List<OrderItem> items = IntStream.range(0, lines.size())
                .mapToObj(i -> new OrderItem(lines.get(i).selection(), quotes.get(i), lines.get(i).quantity()))
                .toList();
        Order order = new Order(memberId, idempotencyKey, address, items, request.customisationAgreed());
        if (order.getTotalAmount() != request.expectedTotal()) {
            throw new BusinessException(OrderErrorCode.ORDER_AMOUNT_CHANGED,
                    Map.of("totalAmount", order.getTotalAmount()));
        }
        return order;
    }

    /** 찾은 뒤 잠그기 전에 끝난 주문은 뺀다. */
    private List<Order> lockPendingOrders(long memberId) {
        return orders.findIdsByMemberIdAndStatus(memberId, OrderStatus.PENDING_PAYMENT).stream()
                .map(id -> orders.findByIdForUpdate(id).orElseThrow())
                .filter(order -> order.getStatus() == OrderStatus.PENDING_PAYMENT)
                .toList();
    }

    private static BusinessException withCartItems(OrderErrorCode errorCode, List<CartLine> lines,
            Predicate<CartLine> problem) {
        return new BusinessException(errorCode,
                Map.of("cartItemIds", lines.stream().filter(problem).map(CartLine::id).toList()));
    }

    /** @param expectedTotal 고객이 화면에서 본 총액 */
    public record NewOrder(long addressId, int expectedTotal, boolean customisationAgreed) {
    }

    /** @param created 같은 키로 만든 주문이 이미 있었으면 {@code false} */
    public record CreatedOrder(Order order, boolean created) {
    }
}
