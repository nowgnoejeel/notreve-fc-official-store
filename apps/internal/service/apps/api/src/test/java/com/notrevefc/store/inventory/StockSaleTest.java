package com.notrevefc.store.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import java.util.Map;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.inventory.domain.StockChange;
import com.notrevefc.store.inventory.domain.StockChangeRepository;
import com.notrevefc.store.inventory.domain.StockChangeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class StockSaleTest {

    private static final long A = 101;
    private static final long B = 102;
    private static final long ORDER = 7;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    Inventory inventory;

    @Autowired
    StockChangeRepository changes;

    @Autowired
    TransactionTemplate transaction;

    @BeforeEach
    void 재고_행을_만든다() {
        jdbc.update("delete from stock_change");
        jdbc.update("delete from stock");
        transaction.executeWithoutResult(status -> inventory.open(List.of(A, B)));
    }

    @Test
    void 판매하면_실재고와_선점이_함께_줄어든다() {
        setStock(A, 5, 2);

        sell(Map.of(A, 2));

        assertThat(level(A)).isEqualTo(new StockLevel(3, 0));
        assertThat(allChanges()).singleElement().satisfies(change -> {
            assertThat(change.getType()).isEqualTo(StockChangeType.SALE);
            assertThat(change.getQuantity()).isEqualTo(-2);
            assertThat(change.getOnHandAfter()).isEqualTo(3);
            assertThat(change.getReservedAfter()).isZero();
            assertThat(change.getReason()).isEqualTo("Paid");
            assertThat(change.getOrderId()).isEqualTo(ORDER);
            assertThat(change.getAdminId()).isNull();
        });
    }

    @Test
    void 선점한_것보다_많이_팔_수_없다() {
        setStock(A, 5, 2);

        assertThatThrownBy(() -> sell(Map.of(A, 3))).isInstanceOf(IllegalStateException.class);

        assertThat(level(A)).isEqualTo(new StockLevel(5, 2));
        assertThat(allChanges()).isEmpty();
    }

    @Test
    void 선점이_풀린_뒤에도_재고가_있으면_판다() {
        setStock(A, 3, 0);

        assertThat(sellIfAvailable(Map.of(A, 2))).isTrue();

        assertThat(level(A)).isEqualTo(new StockLevel(1, 0));
        assertThat(allChanges())
                .extracting(StockChange::getType, StockChange::getQuantity, StockChange::getOnHandAfter,
                        StockChange::getReservedAfter)
                .containsExactly(tuple(StockChangeType.RESERVATION, 2, 3, 2),
                        tuple(StockChangeType.SALE, -2, 1, 0));
    }

    /** B는 실재고가 있어도 다른 주문이 선점해 팔 수 없다. */
    @Test
    void 다시_팔_재고가_부족하면_아무것도_바꾸지_않는다() {
        setStock(A, 5, 0);
        setStock(B, 2, 1);

        Boolean sold = transaction.execute(status -> {
            jdbc.update("insert into cart (member_id) values (999999)");
            return inventory.sellIfAvailable(ORDER, Map.of(A, 2, B, 2));
        });

        assertThat(sold).isFalse();
        assertThat(level(A)).isEqualTo(new StockLevel(5, 0));
        assertThat(level(B)).isEqualTo(new StockLevel(2, 1));
        assertThat(allChanges()).isEmpty();
        // 트랜잭션이 되돌려지지 않아 함께 바꾼 내용은 저장된다.
        assertThat(jdbc.update("delete from cart where member_id = 999999")).isEqualTo(1);
    }

    @Test
    void 판매한_수량을_되돌린다() {
        setStock(A, 3, 1);
        setStock(B, 0, 0);

        transaction.executeWithoutResult(
                status -> inventory.restock(ORDER, Map.of(A, 2, B, 1), "Cancelled by customer"));

        assertThat(level(A)).isEqualTo(new StockLevel(5, 1));
        assertThat(level(B)).isEqualTo(new StockLevel(1, 0));
        assertThat(allChanges())
                .extracting(StockChange::getType, StockChange::getQuantity, StockChange::getOnHandAfter,
                        StockChange::getReservedAfter, StockChange::getReason, StockChange::getOrderId)
                .containsExactly(tuple(StockChangeType.RESTOCK, 2, 5, 1, "Cancelled by customer", ORDER),
                        tuple(StockChangeType.RESTOCK, 1, 1, 0, "Cancelled by customer", ORDER));
        assertThatThrownBy(() -> inventory.restock(ORDER, Map.of(A, 1), "Cancelled by customer"))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void 트랜잭션_없이_팔_수_없다() {
        setStock(A, 5, 2);

        assertThatThrownBy(() -> inventory.sell(ORDER, Map.of(A, 1)))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> inventory.sellIfAvailable(ORDER, Map.of(A, 1)))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    private void sell(Map<Long, Integer> quantities) {
        transaction.executeWithoutResult(status -> inventory.sell(ORDER, quantities));
    }

    private Boolean sellIfAvailable(Map<Long, Integer> quantities) {
        return transaction.execute(status -> inventory.sellIfAvailable(ORDER, quantities));
    }

    private void setStock(long variantId, int onHand, int reserved) {
        jdbc.update("update stock set on_hand = ?, reserved = ? where variant_id = ?", onHand, reserved, variantId);
    }

    private StockLevel level(long variantId) {
        return inventory.levels(List.of(variantId)).get(variantId);
    }

    private List<StockChange> allChanges() {
        return changes.findAll(Sort.by("id"));
    }
}
