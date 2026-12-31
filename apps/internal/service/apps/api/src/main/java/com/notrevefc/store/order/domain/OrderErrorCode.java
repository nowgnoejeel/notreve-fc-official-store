package com.notrevefc.store.order.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum OrderErrorCode implements ErrorCode {

    CART_EMPTY(HttpStatus.CONFLICT, "Your cart is empty."),
    CART_ITEM_NOT_ON_SALE(HttpStatus.CONFLICT, "Some items are no longer available. Please check your cart."),
    OUT_OF_STOCK(HttpStatus.CONFLICT, "Some items do not have enough stock."),
    ORDER_AMOUNT_CHANGED(HttpStatus.CONFLICT, "The order total has changed. Please check the new total."),
    CUSTOMISATION_AGREEMENT_REQUIRED(HttpStatus.BAD_REQUEST,
            "Customised items cannot be cancelled after payment. Please confirm that you agree."),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "Order not found."),
    ORDER_NOT_CANCELLABLE(HttpStatus.CONFLICT, "This order cannot be cancelled."),
    CUSTOMISED_ORDER_NOT_CANCELLABLE(HttpStatus.CONFLICT,
            "Orders with customised items cannot be cancelled after payment."),
    ORDER_NOT_PAYABLE(HttpStatus.CONFLICT, "This order cannot be paid for."),
    ORDER_STATUS_NOT_CHANGEABLE(HttpStatus.CONFLICT, "This action is not available for the current order status.");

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
