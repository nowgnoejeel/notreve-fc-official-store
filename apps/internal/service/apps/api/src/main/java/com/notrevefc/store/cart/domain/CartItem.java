package com.notrevefc.store.cart.domain;

import java.time.Instant;

import com.notrevefc.store.catalog.ItemSelection;
import com.notrevefc.store.catalog.Marking;
import com.notrevefc.store.common.BusinessException;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** 장바구니의 항목. 금액은 저장하지 않고 볼 때마다 현재 금액을 쓴다. */
@Entity
public class CartItem {

    public static final int MAX_QUANTITY = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;

    private Long variantId;

    private Long playerId;

    private String markingName;

    private Integer markingNumber;

    private Long badgeId;

    private int quantity;

    private Instant createdAt;

    protected CartItem() {
    }

    public CartItem(long memberId, ItemSelection selection, int quantity) {
        this.memberId = memberId;
        this.variantId = selection.variantId();
        if (selection.marking() != null) {
            this.playerId = selection.marking().playerId();
            this.markingName = selection.marking().name();
            this.markingNumber = selection.marking().number();
        }
        this.badgeId = selection.badgeId();
        changeQuantity(quantity);
        this.createdAt = Instant.now();
    }

    public void addQuantity(int added) {
        changeQuantity(quantity + added);
    }

    public void changeQuantity(int quantity) {
        if (quantity > MAX_QUANTITY) {
            throw new BusinessException(CartErrorCode.CART_QUANTITY_EXCEEDED);
        }
        this.quantity = quantity;
    }

    public Long getId() {
        return id;
    }

    public ItemSelection getSelection() {
        return new ItemSelection(variantId,
                markingName == null ? null : new Marking(playerId, markingName, markingNumber), badgeId);
    }

    public int getQuantity() {
        return quantity;
    }
}
