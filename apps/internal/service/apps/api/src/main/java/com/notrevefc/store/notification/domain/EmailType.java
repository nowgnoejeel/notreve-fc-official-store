package com.notrevefc.store.notification.domain;

/** 주문마다 종류별로 한 번만 보낸다. */
public enum EmailType {
    ORDER_PAID,
    ORDER_SHIPPED,
    ORDER_CANCELLED
}
