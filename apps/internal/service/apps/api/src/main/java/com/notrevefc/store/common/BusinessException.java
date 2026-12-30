package com.notrevefc.store.common;

/** 업무 규칙에 어긋난 요청. {@link ErrorCode}에 정한 응답으로 바뀐다. */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
