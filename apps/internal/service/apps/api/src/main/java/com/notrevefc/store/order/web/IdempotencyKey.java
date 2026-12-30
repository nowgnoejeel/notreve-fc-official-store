package com.notrevefc.store.order.web;

import java.util.regex.Pattern;

import io.swagger.v3.oas.annotations.media.Schema;

/** 같은 요청이 다시 와도 한 번만 처리하기 위한 키. Spring이 헤더 값을 생성자에 넣어 변환한다. */
@Schema(type = "string", description = "영문, 숫자, 하이픈 1~64자")
public record IdempotencyKey(String value) {

    static final String HEADER = "Idempotency-Key";

    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9-]{1,64}");

    public IdempotencyKey {
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("중복 방지 키의 형식이 올바르지 않습니다.");
        }
    }
}
