package com.notrevefc.store.catalog.domain;

import org.springframework.data.domain.Sort;

/** 고객용 목록의 정렬. 가격이 같아도 순서가 바뀌지 않도록 항상 ID로 끝낸다. */
public enum ProductSort {

    LATEST(Sort.by("id").descending()),
    // ID도 같은 방향이어야 (status, selling_price) 인덱스의 순서를 그대로 쓸 수 있다.
    PRICE_ASC(Sort.by("sellingPrice", "id").ascending()),
    PRICE_DESC(Sort.by("sellingPrice", "id").descending());

    private final Sort order;

    ProductSort(Sort order) {
        this.order = order;
    }

    public Sort order() {
        return order;
    }
}
