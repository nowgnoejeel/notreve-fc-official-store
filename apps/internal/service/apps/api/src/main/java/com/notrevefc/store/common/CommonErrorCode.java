package com.notrevefc.store.common;

import org.springframework.http.HttpStatus;

enum CommonErrorCode implements ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "Please check your details."),
    FILE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "Files must be 5MB or smaller.");

    private final HttpStatus status;
    private final String message;

    CommonErrorCode(HttpStatus status, String message) {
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
