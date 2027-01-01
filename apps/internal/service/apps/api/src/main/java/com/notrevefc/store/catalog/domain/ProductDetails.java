package com.notrevefc.store.catalog.domain;

/**
 * 관리자가 입력하는 상품 정보. 금액은 펜스 단위다.
 *
 * @param salePrice 할인하지 않으면 {@code null}
 * @param audience 구분이 없으면 {@code null}
 * @param clearance 클리어런스로 판매하는지. 할인가가 있어야 한다.
 * @param season 유니폼이 아니면 {@code null}
 * @param kitType 유니폼이 아니면 {@code null}
 * @param markingPrice 이름과 번호를 마킹할 수 없으면 {@code null}
 */
public record ProductDetails(
        String name,
        String description,
        int price,
        Integer salePrice,
        long categoryId,
        Audience audience,
        boolean clearance,
        String season,
        KitType kitType,
        Integer markingPrice) {
}
