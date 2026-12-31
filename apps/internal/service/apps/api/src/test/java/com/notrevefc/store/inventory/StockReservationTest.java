package com.notrevefc.store.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.TestLogin;
import com.notrevefc.store.member.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class StockReservationTest {

    private static final long A = 101;
    private static final long B = 102;
    private static final long C = 103;
    private static final long ORDER = 7;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    @Autowired
    Inventory inventory;

    @Autowired
    TransactionTemplate transaction;

    @BeforeEach
    void 재고_행을_만든다() {
        jdbc.update("delete from stock_change");
        jdbc.update("delete from stock");
        transaction.executeWithoutResult(status -> inventory.open(List.of(A, B, C)));
    }

    @Test
    void 선점하고_풀면_이력이_남는다() throws Exception {
        setOnHand(A, 5);

        reserve(ORDER, Map.of(A, 3));
        assertThat(level(A)).isEqualTo(new StockLevel(5, 3));
        assertThat(level(A).available()).isEqualTo(2);

        release(ORDER, Map.of(A, 3), "Cancelled by customer");
        assertThat(level(A)).isEqualTo(new StockLevel(5, 0));

        mvc.perform(get("/api/admin/stocks/" + A + "/changes").cookie(testLogin.loginOnly(Role.ADMIN).cookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].type").value(contains("RELEASE", "RESERVATION")))
                .andExpect(jsonPath("$.items[*].quantity").value(contains(-3, 3)))
                .andExpect(jsonPath("$.items[*].onHandAfter").value(contains(5, 5)))
                .andExpect(jsonPath("$.items[*].reservedAfter").value(contains(0, 3)))
                .andExpect(jsonPath("$.items[*].orderId").value(contains((int) ORDER, (int) ORDER)))
                .andExpect(jsonPath("$.items[*].reason").value(contains("Cancelled by customer", "Reserved for order")))
                .andExpect(jsonPath("$.items[*].adminId").value(contains(null, null)));
    }

    @Test
    void 하나라도_부족하면_아무것도_선점하지_않는다() {
        setOnHand(A, 5);
        setOnHand(B, 1);

        NotEnoughStockException exception = catchThrowableOfType(NotEnoughStockException.class,
                () -> reserve(ORDER, Map.of(A, 2, B, 2, C, 1)));

        assertThat(exception.variantIds()).containsExactlyInAnyOrder(B, C);
        assertThat(exception.errorCode().code()).isEqualTo("STOCK_NOT_ENOUGH");
        assertThat(inventory.levels(List.of(A, B, C))).isEqualTo(
                Map.of(A, new StockLevel(5, 0), B, new StockLevel(1, 0), C, new StockLevel(0, 0)));
        assertThat(changeCount()).isZero();
    }

    @Test
    void 동시에_선점해도_재고를_넘지_않는다() throws Exception {
        setOnHand(A, 5);

        List<Boolean> results = Concurrently.call(20, () -> {
            try {
                reserve(ORDER, Map.of(A, 1));
                return true;
            } catch (NotEnoughStockException exception) {
                return false;
            }
        });

        assertThat(Collections.frequency(results, true)).isEqualTo(5);
        assertThat(level(A)).isEqualTo(new StockLevel(5, 5));
        assertThat(changeCount()).isEqualTo(5);
    }

    @Test
    void 순서가_반대인_선점도_교착되지_않는다() throws Exception {
        setOnHand(A, 20);
        setOnHand(B, 20);
        AtomicInteger turn = new AtomicInteger();

        Concurrently.call(20, () -> {
            reserve(ORDER, turn.getAndIncrement() % 2 == 0 ? inOrder(A, B) : inOrder(B, A));
            return null;
        });

        assertThat(level(A)).isEqualTo(new StockLevel(20, 20));
        assertThat(level(B)).isEqualTo(new StockLevel(20, 20));
    }

    @Test
    void 선점한_것보다_많이_풀_수_없다() {
        setOnHand(A, 5);
        reserve(ORDER, Map.of(A, 2));

        assertThatThrownBy(() -> release(ORDER, Map.of(A, 3), "Cancelled by customer"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(level(A)).isEqualTo(new StockLevel(5, 2));
        assertThat(changeCount()).isEqualTo(1);
    }

    @Test
    void 트랜잭션_없이_선점할_수_없다() {
        setOnHand(A, 5);

        assertThatThrownBy(() -> inventory.lock(List.of(A))).isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> inventory.reserve(ORDER, Map.of(A, 1)))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> inventory.release(ORDER, Map.of(A, 1), "Cancelled by customer"))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    private void reserve(long orderId, Map<Long, Integer> quantities) {
        transaction.executeWithoutResult(status -> inventory.reserve(orderId, quantities));
    }

    private void release(long orderId, Map<Long, Integer> quantities, String reason) {
        transaction.executeWithoutResult(status -> inventory.release(orderId, quantities, reason));
    }

    private static Map<Long, Integer> inOrder(long first, long second) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        quantities.put(first, 1);
        quantities.put(second, 1);
        return quantities;
    }

    private void setOnHand(long variantId, int onHand) {
        jdbc.update("update stock set on_hand = ? where variant_id = ?", onHand, variantId);
    }

    private StockLevel level(long variantId) {
        return inventory.levels(List.of(variantId)).get(variantId);
    }

    private int changeCount() {
        return jdbc.queryForObject("select count(*) from stock_change", Integer.class);
    }
}
