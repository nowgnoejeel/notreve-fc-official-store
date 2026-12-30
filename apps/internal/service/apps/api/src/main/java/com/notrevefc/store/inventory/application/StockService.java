package com.notrevefc.store.inventory.application;

import java.util.Collection;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.inventory.StockLevel;
import com.notrevefc.store.inventory.domain.InventoryErrorCode;
import com.notrevefc.store.inventory.domain.Stock;
import com.notrevefc.store.inventory.domain.StockChange;
import com.notrevefc.store.inventory.domain.StockChangeRepository;
import com.notrevefc.store.inventory.domain.StockChangeType;
import com.notrevefc.store.inventory.domain.StockRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 수량을 바꿀 때는 재고 행을 먼저 잠가 동시 요청에도 수량과 이력이 맞게 한다. */
@Service
public class StockService {

    private final StockRepository stocks;
    private final StockChangeRepository changes;
    private final EntityManager entityManager;

    StockService(StockRepository stocks, StockChangeRepository changes, EntityManager entityManager) {
        this.stocks = stocks;
        this.changes = changes;
        this.entityManager = entityManager;
    }

    @Transactional
    public void open(Collection<Long> variantIds) {
        // ID를 직접 정하는 엔티티를 save()로 저장하면 이미 있는 재고를 0으로 덮어쓴다.
        variantIds.forEach(variantId -> entityManager.persist(new Stock(variantId)));
    }

    @Transactional(readOnly = true)
    public Map<Long, StockLevel> levels(Collection<Long> variantIds) {
        return stocks.findAllById(variantIds).stream().collect(Collectors.toMap(Stock::getVariantId, Stock::level));
    }

    @Transactional
    public StockLevel receive(long variantId, int quantity, String reason, Long adminId) {
        return change(variantId, stock -> stock.receive(quantity), StockChangeType.RECEIPT, quantity, reason, adminId);
    }

    /** @param quantity 늘리면 양수, 줄이면 음수 */
    @Transactional
    public StockLevel adjust(long variantId, int quantity, String reason, Long adminId) {
        return change(variantId, stock -> stock.adjust(quantity), StockChangeType.ADJUSTMENT, quantity, reason,
                adminId);
    }

    /** 최신순으로 반환한다. */
    @Transactional(readOnly = true)
    public Page<StockChange> changes(long variantId, PageQuery page) {
        if (!stocks.existsById(variantId)) {
            throw stockNotFound();
        }
        return changes.findByVariantId(variantId, page.toPageable(Sort.by("id").descending()));
    }

    private StockLevel change(long variantId, Consumer<Stock> change, StockChangeType type, int quantity,
            String reason, Long adminId) {
        Stock stock = stocks.findByIdForUpdate(variantId).orElseThrow(StockService::stockNotFound);
        change.accept(stock);
        changes.save(new StockChange(stock, type, quantity, reason, adminId));
        return stock.level();
    }

    private static BusinessException stockNotFound() {
        return new BusinessException(InventoryErrorCode.STOCK_NOT_FOUND);
    }
}
