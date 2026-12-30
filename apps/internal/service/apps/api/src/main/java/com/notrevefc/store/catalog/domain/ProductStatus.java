package com.notrevefc.store.catalog.domain;

public enum ProductStatus {

    /** 준비 중. 고객에게 보이지 않는다. */
    DRAFT,
    /** 판매 중. */
    ON_SALE,
    /** 판매 중지. 고객에게 보이지 않는다. */
    STOPPED;

    /** 한 번 판매한 상품은 준비 중으로 돌아가지 않는다. */
    boolean canChangeTo(ProductStatus next) {
        return switch (this) {
            case DRAFT, STOPPED -> next == ON_SALE;
            case ON_SALE -> next == STOPPED;
        };
    }
}
