package com.notrevefc.store.inventory.domain;

public enum StockChangeType {

    /** 새 물량이 들어옴. */
    RECEIPT,
    /** 파손이나 실사 결과를 반영함. */
    ADJUSTMENT
}
