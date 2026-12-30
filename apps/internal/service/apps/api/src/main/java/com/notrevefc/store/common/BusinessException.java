package com.notrevefc.store.common;

import java.util.Map;

/** 업무 규칙에 어긋난 요청. {@link ErrorCode}에 정한 응답으로 바뀐다. */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, Object> properties;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, Map.of());
    }

    /** @param properties 오류 응답 본문에 더할 항목 */
    public BusinessException(ErrorCode errorCode, Map<String, Object> properties) {
        super(errorCode.message());
        this.errorCode = errorCode;
        this.properties = Map.copyOf(properties);
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public Map<String, Object> properties() {
        return properties;
    }
}
