package com.notrevefc.store.inventory;

/**
 * 옵션 하나의 재고.
 *
 * @param onHand 실재고
 * @param reserved 결제를 기다리는 주문이 선점한 수량
 */
public record StockLevel(int onHand, int reserved) {

    /** 새로 판매할 수 있는 수량. */
    public int available() {
        return onHand - reserved;
    }
}
