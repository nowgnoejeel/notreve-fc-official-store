package com.notrevefc.store.catalog.domain;

/** 상품에 적용할 규칙을 정하는 유형. */
public enum ProductType {

    KIT_SHIRT, KIT_OTHER, GENERAL;

    /** 시즌과 유니폼 종류가 필요한지 */
    public boolean isKit() {
        return this != GENERAL;
    }

    /** 이름과 번호, 배지를 붙일 수 있는지 */
    public boolean isCustomisable() {
        return this == KIT_SHIRT;
    }
}
