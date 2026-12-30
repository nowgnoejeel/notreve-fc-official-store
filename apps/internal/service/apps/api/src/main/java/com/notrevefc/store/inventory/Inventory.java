package com.notrevefc.store.inventory;

import java.util.Collection;
import java.util.Map;

import com.notrevefc.store.inventory.application.StockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 다른 모듈이 쓰는 재고 기능. */
@Service
public class Inventory {

    private final StockService stockService;

    Inventory(StockService stockService) {
        this.stockService = stockService;
    }

    /** 새 옵션의 재고를 0으로 만든다. 옵션만 저장되는 일이 없도록 옵션을 저장한 트랜잭션에서 호출해야 한다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void open(Collection<Long> variantIds) {
        stockService.open(variantIds);
    }

    /** 재고가 없는 옵션 ID는 결과에 넣지 않는다. */
    public Map<Long, StockLevel> levels(Collection<Long> variantIds) {
        return stockService.levels(variantIds);
    }

    /** @param adminId 관리자가 직접 입고하지 않았으면 {@code null} */
    public StockLevel receive(long variantId, int quantity, String reason, Long adminId) {
        return stockService.receive(variantId, quantity, reason, adminId);
    }
}
