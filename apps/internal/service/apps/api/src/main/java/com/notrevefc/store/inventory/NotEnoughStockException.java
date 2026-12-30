package com.notrevefc.store.inventory;

import java.util.Set;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.inventory.domain.InventoryErrorCode;

/** 판매 가능한 수량보다 많이 선점하려 했다. */
public class NotEnoughStockException extends BusinessException {

    private final Set<Long> variantIds;

    public NotEnoughStockException(Set<Long> variantIds) {
        super(InventoryErrorCode.STOCK_NOT_ENOUGH);
        this.variantIds = Set.copyOf(variantIds);
    }

    /** 재고가 부족한 옵션 전부. */
    public Set<Long> variantIds() {
        return variantIds;
    }
}
