package com.notrevefc.store.catalog;

/**
 * 고객이 고른 상품 한 벌의 구성. 값이 모두 같으면 같은 항목이다.
 *
 * @param marking 이름과 번호를 마킹하지 않으면 {@code null}
 * @param badgeId 배지를 붙이지 않으면 {@code null}
 */
public record ItemSelection(long variantId, Marking marking, Long badgeId) {
}
