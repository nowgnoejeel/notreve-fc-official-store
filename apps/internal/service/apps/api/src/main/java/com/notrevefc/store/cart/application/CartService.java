package com.notrevefc.store.cart.application;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.notrevefc.store.cart.CartLine;
import com.notrevefc.store.cart.domain.CartErrorCode;
import com.notrevefc.store.cart.domain.CartItem;
import com.notrevefc.store.cart.domain.CartItemRepository;
import com.notrevefc.store.catalog.Catalog;
import com.notrevefc.store.catalog.ItemQuote;
import com.notrevefc.store.catalog.ItemSelection;
import com.notrevefc.store.catalog.MarkingChoice;
import com.notrevefc.store.common.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** 장바구니를 바꿀 때는 다른 조회보다 먼저 장바구니를 잠가, 동시 요청에도 최신 항목을 보고 한도를 지킨다. */
@Service
public class CartService {

    private static final int MAX_ITEMS = 20;

    private final CartItemRepository items;
    private final Catalog catalog;
    private final TransactionTemplate transaction;

    CartService(CartItemRepository items, Catalog catalog, TransactionTemplate transaction) {
        this.items = items;
        this.catalog = catalog;
        this.transaction = transaction;
    }

    @Transactional(readOnly = true)
    public CartView get(long memberId) {
        List<CartLine> lines = lines(memberId);
        List<ItemQuote> quotes = catalog.quote(lines.stream().map(CartLine::selection).toList());
        return new CartView(IntStream.range(0, lines.size())
                .mapToObj(i -> new QuotedLine(lines.get(i), quotes.get(i)))
                .toList());
    }

    /** 같은 구성이 이미 있으면 수량을 더한다. 장바구니를 먼저 만들어 커밋해야 하므로 트랜잭션 안에서 호출할 수 없다. */
    @Transactional(propagation = Propagation.NEVER)
    public CartView add(long memberId, long variantId, MarkingChoice marking, Long badgeId, int quantity) {
        items.createCart(memberId);
        return transaction.execute(status -> {
            items.lockCart(memberId);
            addItem(memberId, catalog.select(variantId, marking, badgeId), quantity);
            return get(memberId);
        });
    }

    private void addItem(long memberId, ItemSelection selection, int quantity) {
        List<CartItem> current = items.findByMemberIdOrderById(memberId);
        current.stream()
                .filter(item -> item.getSelection().equals(selection))
                .findFirst()
                .ifPresentOrElse(item -> item.addQuantity(quantity), () -> {
                    if (current.size() >= MAX_ITEMS) {
                        throw new BusinessException(CartErrorCode.CART_ITEM_LIMIT_EXCEEDED);
                    }
                    items.save(new CartItem(memberId, selection, quantity));
                });
    }

    @Transactional
    public CartView changeQuantity(long memberId, long itemId, int quantity) {
        items.lockCart(memberId);
        getItem(memberId, itemId).changeQuantity(quantity);
        return get(memberId);
    }

    @Transactional
    public void delete(long memberId, long itemId) {
        items.lockCart(memberId);
        items.delete(getItem(memberId, itemId));
    }

    @Transactional(readOnly = true)
    public List<CartLine> lines(long memberId) {
        return items.findByMemberIdOrderById(memberId).stream()
                .map(item -> new CartLine(item.getId(), item.getSelection(), item.getQuantity()))
                .toList();
    }

    @Transactional
    public List<CartLine> lockLines(long memberId) {
        items.lockCart(memberId);
        return lines(memberId);
    }

    /** @param quantities 항목 ID별 수량 */
    @Transactional
    public void removeOrdered(long memberId, Map<Long, Integer> quantities) {
        items.lockCart(memberId);
        for (CartItem item : items.findByMemberIdOrderById(memberId)) {
            int remaining = item.getQuantity() - quantities.getOrDefault(item.getId(), 0);
            if (remaining > 0) {
                item.changeQuantity(remaining);
            } else {
                items.delete(item);
            }
        }
    }

    /** 다른 회원의 항목은 존재 여부를 알리지 않고 없는 항목으로 다룬다. */
    private CartItem getItem(long memberId, long itemId) {
        return items.findByIdAndMemberId(itemId, memberId)
                .orElseThrow(() -> new BusinessException(CartErrorCode.CART_ITEM_NOT_FOUND));
    }

    public record CartView(List<QuotedLine> lines) {

        /** 지금 살 수 있는 항목만 더한다. */
        public int itemsAmount() {
            return lines.stream().filter(line -> line.quote().onSale()).mapToInt(QuotedLine::amount).sum();
        }
    }

    public record QuotedLine(CartLine line, ItemQuote quote) {

        public int amount() {
            return quote.unitAmount() * line.quantity();
        }
    }
}
