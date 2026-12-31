package com.notrevefc.store.member.application;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum MemberErrorCode implements ErrorCode {

    EMAIL_DUPLICATED(HttpStatus.CONFLICT, "This email address is already registered."),
    // 가입 여부를 알 수 없도록 없는 이메일과 틀린 비밀번호를 구분하지 않는다.
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "Incorrect email address or password."),
    LOGIN_REQUIRED(HttpStatus.UNAUTHORIZED, "Please sign in to continue."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "You do not have permission to do this."),
    ADDRESS_NOT_FOUND(HttpStatus.NOT_FOUND, "Address not found."),
    ADDRESS_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "You can save up to 10 addresses.");

    private final HttpStatus status;
    private final String message;

    MemberErrorCode(HttpStatus status, String message) {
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
