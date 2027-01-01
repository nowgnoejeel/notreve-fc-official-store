package com.notrevefc.store.catalog.domain;

import org.springframework.data.jpa.domain.Specification;

/** 고객 화면의 메뉴. 메뉴마다 정해진 조건의 상품 목록으로 연결한다. */
public enum Menu {

    KITS(ProductSpecifications.inGroup(CategoryGroup.KITS)),
    TRAINING(ProductSpecifications.inGroup(CategoryGroup.TRAINING)),
    MEN(ProductSpecifications.forAudience(Audience.MEN)),
    WOMEN(ProductSpecifications.forAudience(Audience.WOMEN)),
    KIDS(ProductSpecifications.forAudience(Audience.KIDS)),
    RETRO(ProductSpecifications.inGroup(CategoryGroup.RETRO)),
    ACCESSORIES(ProductSpecifications.inGroup(CategoryGroup.ACCESSORIES)),
    CLEARANCE(ProductSpecifications.onClearance());

    private final Specification<Product> condition;

    Menu(Specification<Product> condition) {
        this.condition = condition;
    }

    public Specification<Product> condition() {
        return condition;
    }
}
