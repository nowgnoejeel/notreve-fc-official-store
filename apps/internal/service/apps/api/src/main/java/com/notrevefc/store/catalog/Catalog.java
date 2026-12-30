package com.notrevefc.store.catalog;

import java.util.List;

import com.notrevefc.store.catalog.application.ItemQuoteService;
import org.springframework.stereotype.Service;

/** 다른 모듈이 쓰는 상품 기능. */
@Service
public class Catalog {

    private final ItemQuoteService itemQuoteService;

    Catalog(ItemQuoteService itemQuoteService) {
        this.itemQuoteService = itemQuoteService;
    }

    /**
     * 지금 살 수 있는 구성인지 확인하고, 선수를 골랐으면 현재 이름과 번호를 담는다. 재고는 확인하지 않는다.
     *
     * @param marking 입력 형식을 검사한 값. 마킹하지 않으면 {@code null}
     * @param badgeId 배지를 붙이지 않으면 {@code null}
     */
    public ItemSelection select(long variantId, MarkingChoice marking, Long badgeId) {
        return itemQuoteService.select(variantId, marking, badgeId);
    }

    /** {@code selections}와 같은 순서로 반환한다. */
    public List<ItemQuote> quote(List<ItemSelection> selections) {
        return itemQuoteService.quote(selections);
    }
}
