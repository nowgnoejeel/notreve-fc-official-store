package com.notrevefc.store.order.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum OrderErrorCode implements ErrorCode {

    CART_EMPTY(HttpStatus.CONFLICT, "장바구니가 비어 있습니다."),
    CART_ITEM_NOT_ON_SALE(HttpStatus.CONFLICT, "지금 살 수 없는 항목이 있습니다. 장바구니를 확인해 주세요."),
    OUT_OF_STOCK(HttpStatus.CONFLICT, "재고가 부족한 항목이 있습니다."),
    ORDER_AMOUNT_CHANGED(HttpStatus.CONFLICT, "주문 금액이 바뀌었습니다. 새 금액을 확인해 주세요."),
    CUSTOMISATION_AGREEMENT_REQUIRED(HttpStatus.BAD_REQUEST,
            "마킹이나 배지가 있는 상품은 결제 후 취소할 수 없습니다. 동의해 주세요."),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다."),
    ORDER_NOT_CANCELLABLE(HttpStatus.CONFLICT, "취소할 수 없는 주문입니다."),
    CUSTOMISED_ORDER_NOT_CANCELLABLE(HttpStatus.CONFLICT, "마킹이나 배지가 있는 주문은 결제 후 취소할 수 없습니다."),
    ORDER_NOT_PAYABLE(HttpStatus.CONFLICT, "결제할 수 없는 주문입니다."),
    ORDER_STATUS_NOT_CHANGEABLE(HttpStatus.CONFLICT, "지금 상태에서는 할 수 없는 작업입니다.");

    private final HttpStatus status;
    private final String message;

    OrderErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    @Override
    public HttpStatus status() {
        return status;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public String message() {
        return message;
    }
}
