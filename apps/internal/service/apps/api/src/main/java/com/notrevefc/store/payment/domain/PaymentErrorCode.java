package com.notrevefc.store.payment.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum PaymentErrorCode implements ErrorCode {

    INVALID_SIGNATURE(HttpStatus.UNAUTHORIZED, "서명이 올바르지 않습니다."),
    PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "결제를 찾을 수 없습니다."),
    PAYMENT_REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "확인할 결제를 찾을 수 없습니다."),
    PAYMENT_REVIEW_ALREADY_RESOLVED(HttpStatus.CONFLICT, "이미 처리한 항목입니다."),
    REFUND_NOT_RETRYABLE(HttpStatus.CONFLICT, "실패한 환불만 다시 시도할 수 있습니다.");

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
