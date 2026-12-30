package com.notrevefc.store.catalog;

/**
 * 고른 구성의 현재 상품 정보와 한 벌의 금액. 금액은 펜스 단위다.
 *
 * @param imageUrl 이미지가 없으면 {@code null}
 * @param salePrice 할인하지 않으면 {@code null}
 * @param markingPrice 마킹하지 않거나 더는 마킹할 수 없으면 0
 * @param badgeName 배지를 붙이지 않거나 배지가 삭제됐으면 {@code null}
 * @param badgePrice 배지를 붙이지 않거나 배지가 삭제됐으면 0
 * @param onSale 고른 구성 그대로 지금 살 수 있는지. 품절 여부는 포함하지 않는다.
 */
public record ItemQuote(long productId, String productName, String imageUrl, String size, int price,
        Integer salePrice, int markingPrice, String badgeName, int badgePrice, boolean onSale) {

    /** 마킹과 배지를 뺀 실제 판매가. */
    public int sellingPrice() {
        return salePrice == null ? price : salePrice;
    }

    /** 마킹과 배지를 포함한 한 벌의 금액. */
    public int unitAmount() {
        return sellingPrice() + markingPrice + badgePrice;
    }
}
