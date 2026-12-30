package com.notrevefc.store.inventory;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class StockTest {

    private static final long VARIANT = 101;
    private static final long UNKNOWN_VARIANT = 999;
    private static final String PASSWORD = "password1!";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MemberRepository members;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    Inventory inventory;

    @Autowired
    TransactionTemplate transaction;

    private long adminId;
    private Cookie session;

    @BeforeEach
    void 재고_행을_만들고_관리자로_로그인한다() throws Exception {
        jdbc.update("delete from stock_change");
        jdbc.update("delete from stock");
        jdbc.update("delete from member");
        open(VARIANT);
        adminId = members.save(member("admin@example.com", Role.ADMIN)).getId();
        session = login("admin@example.com");
    }

    @Test
    void 입고하면_재고가_늘고_이력이_남는다() throws Exception {
        receive(VARIANT, 10, " 첫 입고 ").andExpect(status().isOk())
                .andExpect(jsonPath("$.onHand").value(10))
                .andExpect(jsonPath("$.reserved").value(0))
                .andExpect(jsonPath("$.available").value(10));

        changes(VARIANT, "").andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].type").value("RECEIPT"))
                .andExpect(jsonPath("$.items[0].quantity").value(10))
                .andExpect(jsonPath("$.items[0].onHandAfter").value(10))
                .andExpect(jsonPath("$.items[0].reason").value("첫 입고"))
                .andExpect(jsonPath("$.items[0].adminId").value(adminId))
                .andExpect(jsonPath("$.items[0].createdAt").isNotEmpty());
    }

    @Test
    void 조정하면_증감량만큼_바뀐다() throws Exception {
        setStock(10, 0);

        adjust(VARIANT, -3, "파손").andExpect(status().isOk()).andExpect(jsonPath("$.onHand").value(7));
        adjust(VARIANT, 2, "실사").andExpect(status().isOk()).andExpect(jsonPath("$.onHand").value(9));

        changes(VARIANT, "")
                .andExpect(jsonPath("$.items[*].type").value(contains("ADJUSTMENT", "ADJUSTMENT")))
                .andExpect(jsonPath("$.items[*].quantity").value(contains(2, -3)))
                .andExpect(jsonPath("$.items[*].onHandAfter").value(contains(9, 7)));
    }

    @Test
    void 선점한_수량보다_적게_줄일_수_없다() throws Exception {
        setStock(5, 3);

        adjust(VARIANT, -3, "파손").andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("STOCK_NOT_ENOUGH"));
        assertThat(onHand()).isEqualTo(5);
        assertThat(changeCount()).isZero();

        adjust(VARIANT, -2, "파손").andExpect(status().isOk())
                .andExpect(jsonPath("$.onHand").value(3))
                .andExpect(jsonPath("$.available").value(0));
    }

    @Test
    void 동시에_입고해도_수량이_맞는다() throws Exception {
        List<Integer> statuses = concurrently(20, () -> receive(VARIANT, 1, "입고"));

        assertThat(statuses).containsOnly(200);
        assertThat(onHand()).isEqualTo(20);
        assertThat(jdbc.queryForList("select on_hand_after from stock_change", Integer.class))
                .containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, 20).boxed().toList());
    }

    @Test
    void 동시에_줄여도_음수가_되지_않는다() throws Exception {
        setStock(5, 0);

        List<Integer> statuses = concurrently(10, () -> adjust(VARIANT, -1, "파손"));

        assertThat(Collections.frequency(statuses, 200)).isEqualTo(5);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(5);
        assertThat(onHand()).isZero();
        assertThat(changeCount()).isEqualTo(5);
    }

    @ParameterizedTest
    @CsvSource({"receipts, 0", "receipts, -1", "receipts, 10001", "receipts, null",
            "adjustments, 0", "adjustments, -10001", "adjustments, 10001", "adjustments, null"})
    void 잘못된_수량은_거절한다(String path, String quantity) throws Exception {
        change(VARIANT, path, quantity, "사유").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains("quantity")));
        assertThat(changeCount()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"receipts", "adjustments"})
    void 빈_사유와_긴_사유는_거절한다(String path) throws Exception {
        for (String reason : List.of("  ", "가".repeat(201))) {
            change(VARIANT, path, "1", reason).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[*].field").value(contains("reason")));
        }
        change(VARIANT, path, "1", "가".repeat(200)).andExpect(status().isOk());
    }

    @Test
    void 수량의_경계값은_받는다() throws Exception {
        receive(VARIANT, 1, "입고").andExpect(status().isOk());
        receive(VARIANT, 10000, "입고").andExpect(status().isOk());
        adjust(VARIANT, 10000, "실사").andExpect(status().isOk());
        adjust(VARIANT, -10000, "실사").andExpect(status().isOk()).andExpect(jsonPath("$.onHand").value(10001));
    }

    @Test
    void 없는_옵션은_404다() throws Exception {
        for (ResultActions result : List.of(
                receive(UNKNOWN_VARIANT, 1, "입고"),
                adjust(UNKNOWN_VARIANT, 1, "실사"),
                changes(UNKNOWN_VARIANT, ""))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("STOCK_NOT_FOUND"));
        }
    }

    @Test
    void 이력은_최신순으로_나눠_조회한다() throws Exception {
        long other = 102;
        open(other);
        receive(other, 9, "다른 옵션");
        for (int quantity = 1; quantity <= 3; quantity++) {
            receive(VARIANT, quantity, "입고");
        }

        changes(VARIANT, "?pageSize=2")
                .andExpect(jsonPath("$.items[*].quantity").value(contains(3, 2)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.totalCount").value(3));
        changes(VARIANT, "?page=1&pageSize=2")
                .andExpect(jsonPath("$.items[*].quantity").value(contains(1)))
                .andExpect(jsonPath("$.page").value(1));
        changes(VARIANT, "").andExpect(jsonPath("$.pageSize").value(24));
    }

    @ParameterizedTest
    @CsvSource({"page=-1, page", "page=100001, page", "page=abc, page", "pageSize=0, pageSize",
            "pageSize=61, pageSize"})
    void 잘못된_페이지_조건은_입력_오류다(String query, String field) throws Exception {
        String body = changes(VARIANT, "?" + query).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(field)))
                .andReturn().getResponse().getContentAsString();
        // 변환 오류의 내부 메시지를 그대로 보여주지 않는다.
        assertThat(body).doesNotContain("Failed to convert");
    }

    @Test
    void 고객은_재고를_바꿀_수_없다() throws Exception {
        members.save(member("fan@example.com", Role.CUSTOMER));
        session = login("fan@example.com");

        receive(VARIANT, 1, "입고").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        assertThat(onHand()).isZero();
    }

    @Test
    void 트랜잭션_없이_재고_행을_만들_수_없다() {
        assertThatThrownBy(() -> inventory.open(List.of(102L)))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void 이미_있는_재고_행은_덮어쓰지_않는다() {
        setStock(5, 0);

        assertThatThrownBy(() -> open(VARIANT)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(onHand()).isEqualTo(5);
    }

    @Test
    void 여러_옵션의_재고를_한_번에_조회한다() {
        open(102);
        setStock(5, 3);

        assertThat(inventory.levels(List.of(VARIANT, 102L, UNKNOWN_VARIANT)))
                .isEqualTo(Map.of(VARIANT, new StockLevel(5, 3), 102L, new StockLevel(0, 0)));
    }

    @Test
    void 관리자_없이_입고한_이력도_남긴다() {
        assertThat(inventory.receive(VARIANT, 4, "예시 데이터", null)).isEqualTo(new StockLevel(4, 0));

        assertThat(jdbc.queryForMap("select * from stock_change")).containsEntry("admin_id", null);
    }

    private void open(long variantId) {
        transaction.executeWithoutResult(status -> inventory.open(List.of(variantId)));
    }

    private void setStock(int onHand, int reserved) {
        jdbc.update("update stock set on_hand = ?, reserved = ? where variant_id = ?", onHand, reserved, VARIANT);
    }

    private int onHand() {
        return jdbc.queryForObject("select on_hand from stock where variant_id = ?", Integer.class, VARIANT);
    }

    private int changeCount() {
        return jdbc.queryForObject("select count(*) from stock_change", Integer.class);
    }

    private ResultActions receive(long variantId, int quantity, String reason) throws Exception {
        return change(variantId, "receipts", String.valueOf(quantity), reason);
    }

    private ResultActions adjust(long variantId, int quantity, String reason) throws Exception {
        return change(variantId, "adjustments", String.valueOf(quantity), reason);
    }

    private ResultActions change(long variantId, String path, String quantity, String reason) throws Exception {
        return mvc.perform(post("/api/admin/stocks/" + variantId + "/" + path)
                .with(csrfCookie()).cookie(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"quantity": %s, "reason": "%s"}
                        """.formatted(quantity, reason)));
    }

    private ResultActions changes(long variantId, String query) throws Exception {
        return mvc.perform(get("/api/admin/stocks/" + variantId + "/changes" + query).cookie(session));
    }

    private static List<Integer> concurrently(int requests, Request request) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(requests)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return request.send().andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
        }
        return statuses;
    }

    private Member member(String email, Role role) {
        return new Member(email, passwordEncoder.encode(PASSWORD), "김팬", role);
    }

    private Cookie login(String email) throws Exception {
        Cookie cookie = mvc.perform(post("/api/auth/login").with(csrfCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private interface Request {

        ResultActions send() throws Exception;
    }
}
