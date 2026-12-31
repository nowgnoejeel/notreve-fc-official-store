package com.notrevefc.store.notification.domain;

public enum EmailStatus {
    PENDING,
    SENT,
    /** 여러 번 실패해 더 시도하지 않는다. */
    FAILED
}
