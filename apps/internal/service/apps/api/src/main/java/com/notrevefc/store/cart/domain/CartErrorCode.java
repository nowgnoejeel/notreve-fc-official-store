package com.notrevefc.store.cart.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CartErrorCode implements ErrorCode {

    CART_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "Cart item not found."),
    CART_ITEM_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "Your cart can hold up to 20 different items."),
    CART_QUANTITY_EXCEEDED(HttpStatus.CONFLICT, "You can add up to 10 of the same item.");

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
