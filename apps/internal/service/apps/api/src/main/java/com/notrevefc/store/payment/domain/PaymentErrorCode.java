package com.notrevefc.store.payment.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum PaymentErrorCode implements ErrorCode {

    INVALID_SIGNATURE(HttpStatus.UNAUTHORIZED, "Invalid signature."),
    PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Payment not found."),
    PAYMENT_REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "Payment review not found."),
    PAYMENT_REVIEW_ALREADY_RESOLVED(HttpStatus.CONFLICT, "This review has already been resolved."),
    REFUND_NOT_RETRYABLE(HttpStatus.CONFLICT, "Only failed refunds can be retried.");

    private final HttpStatus status;
    private final String message;

    PaymentErrorCode(HttpStatus status, String message) {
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
