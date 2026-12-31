package com.notrevefc.store.inventory.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum InventoryErrorCode implements ErrorCode {

    STOCK_NOT_FOUND(HttpStatus.NOT_FOUND, "Stock not found."),
    STOCK_NOT_ENOUGH(HttpStatus.CONFLICT, "Stock cannot be reduced by more than the available quantity.");

    private final HttpStatus status;
    private final String message;

    InventoryErrorCode(HttpStatus status, String message) {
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
