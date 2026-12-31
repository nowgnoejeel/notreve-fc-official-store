package com.notrevefc.store.inventory.domain;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.inventory.StockLevel;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** 옵션 하나의 재고. 실재고는 선점한 수량보다 적어질 수 없다. */
@Entity
public class Stock {

    @Id
    private Long variantId;

    private int onHand;

    private int reserved;

    protected Stock() {
    }

    public Stock(long variantId) {
        this.variantId = variantId;
    }

    public void receive(int quantity) {
        onHand += quantity;
    }

    /** @param quantity 늘리면 양수, 줄이면 음수 */
    public void adjust(int quantity) {
        if (onHand + quantity < reserved) {
            throw new BusinessException(InventoryErrorCode.STOCK_NOT_ENOUGH);
        }
        onHand += quantity;
    }

    public boolean canReserve(int quantity) {
        return quantity <= level().available();
    }

    public void reserve(int quantity) {
        if (!canReserve(quantity)) {
            throw new IllegalStateException("판매 가능한 수량보다 많이 선점할 수 없습니다: " + variantId);
        }
        reserved += quantity;
    }

    public void release(int quantity) {
        if (quantity > reserved) {
            throw new IllegalStateException("선점한 수량보다 많이 풀 수 없습니다: " + variantId);
        }
        reserved -= quantity;
    }

    /** 선점한 수량을 판매한다. */
    public void sell(int quantity) {
        if (quantity > reserved) {
            throw new IllegalStateException("선점한 수량보다 많이 팔 수 없습니다: " + variantId);
        }
        onHand -= quantity;
        reserved -= quantity;
    }

    /** 판매한 수량을 되돌린다. */
    public void restock(int quantity) {
        onHand += quantity;
    }

    public Long getVariantId() {
        return variantId;
    }

    public StockLevel level() {
        return new StockLevel(onHand, reserved);
    }
}
