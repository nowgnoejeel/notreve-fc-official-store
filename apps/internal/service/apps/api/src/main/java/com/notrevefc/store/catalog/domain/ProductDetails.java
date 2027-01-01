package com.notrevefc.store.catalog.domain;

import java.util.Set;

/**
 * 관리자가 입력하는 상품 정보. 금액은 펜스 단위다.
 *
 * @param salePrice 할인하지 않으면 {@code null}
 * @param season 유니폼이 아니면 {@code null}
 * @param kitType 유니폼이 아니면 {@code null}
 * @param markingPrice 이름과 번호를 마킹할 수 없으면 {@code null}
 */
public record ProductDetails(
        String name,
        String description,
        int price,
        Integer salePrice,
        Set<LegacyCategory> categories,
        String season,
        KitType kitType,
        Integer markingPrice) {
}
