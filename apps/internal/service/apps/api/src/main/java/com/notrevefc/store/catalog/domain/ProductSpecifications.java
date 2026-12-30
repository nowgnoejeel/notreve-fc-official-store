package com.notrevefc.store.catalog.domain;

import org.springframework.data.jpa.domain.Specification;

/** 상품 목록의 조건. */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> hasStatus(ProductStatus status) {
        return (product, query, builder) -> builder.equal(product.get("status"), status);
    }

    /** 이름의 일부가 같은 상품. {@code %}와 {@code _}도 글자 그대로 찾는다. */
    public static Specification<Product> nameContains(String keyword) {
        String escaped = keyword.replaceAll("[!%_]", "!$0");
        return (product, query, builder) -> builder.like(product.get("name"), "%" + escaped + "%", '!');
    }
}
