package com.notrevefc.store.inventory;

/** 어느 옵션의 재고인지 함께 알려준다. */
public record VariantStock(long variantId, StockLevel level) {
}
