package com.notrevefc.store.cart.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CartErrorCode implements ErrorCode {

    CART_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "장바구니에서 항목을 찾을 수 없습니다."),
    CART_ITEM_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "장바구니에는 항목을 20개까지 담을 수 있습니다."),
    CART_QUANTITY_EXCEEDED(HttpStatus.CONFLICT, "같은 항목은 10개까지 담을 수 있습니다.");

    private final HttpStatus status;
    private final String message;

    CartErrorCode(HttpStatus status, String message) {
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
