package com.notrevefc.store.inventory.domain;

/** 입고와 조정은 실재고를, 선점과 해제는 선점 수량을, 판매는 둘 다 바꾼다. */
public enum StockChangeType {

    /** 새 물량이 들어옴. */
    RECEIPT,
    /** 파손이나 실사 결과를 반영함. */
    ADJUSTMENT,
    /** 주문이 재고를 선점함. */
    RESERVATION,
    /** 주문이 끝나 선점을 풂. */
    RELEASE,
    /** 결제가 완료돼 선점한 재고를 판매함. */
    SALE
}
