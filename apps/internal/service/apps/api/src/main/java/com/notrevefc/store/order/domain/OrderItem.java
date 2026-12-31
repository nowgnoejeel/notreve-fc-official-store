package com.notrevefc.store.order.domain;

import com.notrevefc.store.cart.CartLine;
import com.notrevefc.store.catalog.ItemQuote;
import com.notrevefc.store.catalog.ItemSelection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** 주문한 때의 상품 정보와 금액. 상품이 바뀌어도 고치지 않는다. */
@Entity
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Order order;

    /** 이 값을 저장하기 전에 만든 주문은 {@code null}. */
    private Long cartItemId;

    private Long productId;

    private Long variantId;

    private String productName;

    private String size;

    private int unitPrice;

    private String markingName;

    private Integer markingNumber;

    private int markingPrice;

    private String badgeName;

    private int badgePrice;

    private int quantity;

    private int amount;

    protected OrderItem() {
    }

    public OrderItem(CartLine line, ItemQuote quote) {
        ItemSelection selection = line.selection();
        this.cartItemId = line.id();
        this.productId = quote.productId();
        this.variantId = selection.variantId();
        this.productName = quote.productName();
        this.size = quote.size();
        this.unitPrice = quote.sellingPrice();
        if (selection.marking() != null) {
            this.markingName = selection.marking().name();
            this.markingNumber = selection.marking().number();
        }
        this.markingPrice = quote.markingPrice();
        this.badgeName = quote.badgeName();
        this.badgePrice = quote.badgePrice();
        this.quantity = line.quantity();
        this.amount = quote.unitAmount() * quantity;
    }

    void belongTo(Order order) {
        this.order = order;
    }

    /** 마킹이나 배지가 있는지. */
    public boolean isCustomised() {
        return isMarked() || hasBadge();
    }

    public boolean isMarked() {
        return markingName != null;
    }

    public boolean hasBadge() {
        return badgeName != null;
    }

    /** 이 값을 저장하기 전에 만든 주문은 {@code null}. */
    public Long getCartItemId() {
        return cartItemId;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getVariantId() {
        return variantId;
    }

    public String getProductName() {
        return productName;
    }

    public String getSize() {
        return size;
    }

    /** 마킹과 배지를 뺀 한 벌의 판매가. */
    public int getUnitPrice() {
        return unitPrice;
    }

    public String getMarkingName() {
        return markingName;
    }

    public Integer getMarkingNumber() {
        return markingNumber;
    }

    public int getMarkingPrice() {
        return markingPrice;
    }

    public String getBadgeName() {
        return badgeName;
    }

    public int getBadgePrice() {
        return badgePrice;
    }

    public int getQuantity() {
        return quantity;
    }

    /** 마킹과 배지를 포함한 금액에 수량을 곱한 값. */
    public int getAmount() {
        return amount;
    }
}
