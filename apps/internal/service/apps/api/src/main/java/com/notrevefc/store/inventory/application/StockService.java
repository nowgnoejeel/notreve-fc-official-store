package com.notrevefc.store.inventory.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.inventory.NotEnoughStockException;
import com.notrevefc.store.inventory.StockLevel;
import com.notrevefc.store.inventory.VariantStock;
import com.notrevefc.store.inventory.domain.InventoryErrorCode;
import com.notrevefc.store.inventory.domain.Stock;
import com.notrevefc.store.inventory.domain.StockChange;
import com.notrevefc.store.inventory.domain.StockChangeRepository;
import com.notrevefc.store.inventory.domain.StockChangeType;
import com.notrevefc.store.inventory.domain.StockRepository;
import jakarta.persistence.EntityManager;
import org.jspecify.annotations.Nullable;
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

    /** @param maxAvailable 거르지 않으면 {@code null} */
    @Transactional(readOnly = true)
    public Page<VariantStock> lowest(Collection<Long> variantIds, @Nullable Integer maxAvailable, PageQuery page) {
        return stocks.findLowest(variantIds, maxAvailable, page.toPageable(Sort.unsorted()))
                .map(stock -> new VariantStock(stock.getVariantId(), stock.level()));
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

    /** 재고 행을 ID 순서로 한 번에 잠근다. */
    @Transactional
    public void lock(Collection<Long> variantIds) {
        findAllForUpdate(variantIds);
    }

    /**
     * @param quantities 옵션 ID별 수량
     * @throws NotEnoughStockException 하나라도 부족할 때. 아무것도 선점하지 않는다.
     */
    @Transactional
    public void reserve(long orderId, Map<Long, Integer> quantities) {
        List<Stock> locked = findAllForUpdate(quantities.keySet());
        Set<Long> notEnough = locked.stream()
                .filter(stock -> !stock.canReserve(quantities.get(stock.getVariantId())))
                .map(Stock::getVariantId)
                .collect(Collectors.toSet());
        if (!notEnough.isEmpty()) {
            throw new NotEnoughStockException(notEnough);
        }
        for (Stock stock : locked) {
            reserve(stock, orderId, quantities.get(stock.getVariantId()));
        }
    }

    /** @param quantities 옵션 ID별 수량 */
    @Transactional
    public void release(long orderId, Map<Long, Integer> quantities, String reason) {
        for (Stock stock : findAllForUpdate(quantities.keySet())) {
            int quantity = quantities.get(stock.getVariantId());
            stock.release(quantity);
            changes.save(new StockChange(stock, StockChangeType.RELEASE, -quantity, reason, null, orderId));
        }
    }

    /** @param quantities 옵션 ID별 수량 */
    @Transactional
    public void sell(long orderId, Map<Long, Integer> quantities) {
        for (Stock stock : findAllForUpdate(quantities.keySet())) {
            sell(stock, orderId, quantities.get(stock.getVariantId()));
        }
    }

    /**
     * @param quantities 옵션 ID별 수량
     * @return 하나라도 부족하면 아무것도 바꾸지 않고 {@code false}
     */
    @Transactional
    public boolean sellIfAvailable(long orderId, Map<Long, Integer> quantities) {
        List<Stock> locked = findAllForUpdate(quantities.keySet());
        if (!locked.stream().allMatch(stock -> stock.canReserve(quantities.get(stock.getVariantId())))) {
            return false;
        }
        for (Stock stock : locked) {
            int quantity = quantities.get(stock.getVariantId());
            reserve(stock, orderId, quantity);
            sell(stock, orderId, quantity);
        }
        return true;
    }

    /** @param quantities 옵션 ID별 수량 */
    @Transactional
    public void restock(long orderId, Map<Long, Integer> quantities, String reason) {
        for (Stock stock : findAllForUpdate(quantities.keySet())) {
            int quantity = quantities.get(stock.getVariantId());
            stock.restock(quantity);
            changes.save(new StockChange(stock, StockChangeType.RESTOCK, quantity, reason, null, orderId));
        }
    }

    /** 최신순으로 반환한다. */
    @Transactional(readOnly = true)
    public Page<StockChange> changes(long variantId, PageQuery page) {
        if (!stocks.existsById(variantId)) {
            throw stockNotFound();
        }
        return changes.findByVariantId(variantId, page.toPageable(Sort.by("id").descending()));
    }

    private void reserve(Stock stock, long orderId, int quantity) {
        stock.reserve(quantity);
        changes.save(new StockChange(stock, StockChangeType.RESERVATION, quantity, "Reserved for order", null,
                orderId));
    }

    private void sell(Stock stock, long orderId, int quantity) {
        stock.sell(quantity);
        changes.save(new StockChange(stock, StockChangeType.SALE, -quantity, "Paid", null, orderId));
    }

    private StockLevel change(long variantId, Consumer<Stock> change, StockChangeType type, int quantity,
            String reason, Long adminId) {
        Stock stock = stocks.findByIdForUpdate(variantId).orElseThrow(StockService::stockNotFound);
        change.accept(stock);
        changes.save(new StockChange(stock, type, quantity, reason, adminId, null));
        return stock.level();
    }

    private List<Stock> findAllForUpdate(Collection<Long> variantIds) {
        Set<Long> ids = Set.copyOf(variantIds);
        List<Stock> locked = stocks.findAllByIdForUpdate(ids);
        if (locked.size() != ids.size()) {
            throw stockNotFound();
        }
        return locked;
    }

    private static BusinessException stockNotFound() {
        return new BusinessException(InventoryErrorCode.STOCK_NOT_FOUND);
    }
}
