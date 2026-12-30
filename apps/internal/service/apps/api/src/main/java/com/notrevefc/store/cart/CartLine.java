package com.notrevefc.store.cart;

import com.notrevefc.store.catalog.ItemSelection;

/** 장바구니에 담은 항목 하나. */
public record CartLine(long id, ItemSelection selection, int quantity) {
}
