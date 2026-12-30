package com.notrevefc.store.common;

import org.springframework.http.HttpStatus;

/** 오류 응답의 상태, 코드, 사용자에게 보여줄 메시지. 모듈마다 enum으로 구현한다. */
public interface ErrorCode {

    HttpStatus status();

    String code();

    String message();
}
