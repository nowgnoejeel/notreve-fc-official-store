package com.notrevefc.store.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.Set;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestLogin;
import com.notrevefc.store.TestLogin.Session;
import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.member.Role;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

@IntegrationTest
class ProductStockTest {

    private static final String STOCKS = "/api/admin/stocks";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    @Autowired
    TestCatalog testCatalog;

    @Autowired
    ProductAdminService productAdminService;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    private Session session;

    @BeforeEach
    void 상품을_비우고_관리자로_로그인한다() throws Exception {
        StoreTables.clear(jdbc);
        session = testLogin.loginOnly(Role.ADMIN);
    }

    @Test
    void 판매_가능_수량이_적은_순으로_보여준다() throws Exception {
        long first = testCatalog.onSale(named("첫 상품"), Size.S, Size.M);
        long second = testCatalog.onSale(named("둘째 상품"), Size.S, Size.M);
        long three = stock(first, Size.S, 3, 0);
        long one = stock(first, Size.M, 10, 9);
        long none = stock(second, Size.S, 0, 0);
        long alsoThree = stock(second, Size.M, 3, 0);

        list("").andExpect(status().isOk())
                .andExpect(variantIds(none, one, three, alsoThree))
                .andExpect(jsonPath("$.items[*].available").value(contains(0, 1, 3, 3)))
                .andExpect(jsonPath("$.items[1].size").value("M"))
                .andExpect(jsonPath("$.items[1].productId").value(first))
                .andExpect(jsonPath("$.items[1].productName").value("첫 상품"))
                .andExpect(jsonPath("$.items[1].imageUrl").value("/images/test-" + first + ".png"))
                .andExpect(jsonPath("$.items[1].productStatus").value("ON_SALE"))
                .andExpect(jsonPath("$.items[1].onHand").value(10))
                .andExpect(jsonPath("$.items[1].reserved").value(9))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.pageSize").value(24))
                .andExpect(totalCount(4));
    }

    @Test
    void 상태와_이름으로_거른다() throws Exception {
        long draft = productAdminService.create(named("Home Shirt"), Set.of(Size.M));
        long onSale = testCatalog.onSale(named("Away Shirt"), Size.M);
        long stopped = testCatalog.onSale(named("면 100%"), Size.M);
        productAdminService.changeStatus(stopped, ProductStatus.STOPPED);

        list("?status=DRAFT").andExpect(productIds(draft))
                .andExpect(jsonPath("$.items[0].imageUrl").value(nullValue()));
        list("?status=ON_SALE").andExpect(productIds(onSale));
        list("?status=STOPPED").andExpect(productIds(stopped));
        list("?q={q}", " SHIRT ").andExpect(productIds(draft, onSale));
        list("?q={q}", "%").andExpect(productIds(stopped));
        list("?status=DRAFT&q=Shirt").andExpect(productIds(draft)).andExpect(totalCount(1));
        list("?status=&q=&maxAvailable=").andExpect(productIds(draft, onSale, stopped));
    }

    @Test
    void 정한_수량_이하만_센다() throws Exception {
        long product = testCatalog.onSale(named("상품"), Size.S, Size.M, Size.L);
        long none = stock(product, Size.S, 0, 0);
        long five = stock(product, Size.M, 7, 2);
        stock(product, Size.L, 6, 0);

        list("?maxAvailable=5").andExpect(variantIds(none, five)).andExpect(totalCount(2));
        list("?maxAvailable=5&pageSize=1").andExpect(variantIds(none)).andExpect(totalCount(2));
    }

    @Test
    void 나눠서_보여준다() throws Exception {
        long product = testCatalog.onSale(named("상품"), Size.S, Size.M, Size.L, Size.XL, Size.ONE_SIZE);
        stock(product, Size.S, 1, 0);
        stock(product, Size.M, 2, 0);
        stock(product, Size.L, 3, 0);
        stock(product, Size.XL, 4, 0);
        stock(product, Size.ONE_SIZE, 5, 0);

        list("?pageSize=2").andExpect(available(1, 2)).andExpect(totalCount(5));
        list("?pageSize=2&page=1").andExpect(available(3, 4)).andExpect(totalCount(5));
        list("?pageSize=2&page=2").andExpect(available(5)).andExpect(totalCount(5));
        list("?pageSize=2&page=3").andExpect(status().isOk())
                .andExpect(jsonPath("$.items").value(empty())).andExpect(totalCount(5));
    }

    @Test
    void 맞는_상품이_없으면_빈_목록이다() throws Exception {
        testCatalog.onSale(named("상품"), Size.M);

        list("?q=없는 이름&page=1&pageSize=2").andExpect(status().isOk())
                .andExpect(jsonPath("$.items").value(empty()))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(totalCount(0));
    }

    @Test
    void 상품이_늘어도_쿼리_수가_같다() throws Exception {
        testCatalog.onSale(named("상품"), Size.M);
        testCatalog.onSale(named("상품"), Size.M);
        long few = statementsForList();
        for (int i = 0; i < 18; i++) {
            testCatalog.onSale(named("상품"), Size.M);
        }

        assertThat(statementsForList()).isEqualTo(few).isPositive();
    }

    @ParameterizedTest
    @ValueSource(strings = {"status=NONE", "q=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", "maxAvailable=-1",
            "maxAvailable=10001", "page=-1"})
    void 잘못된_조건은_입력_오류다(String query) throws Exception {
        list("?" + query).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(query.split("=")[0])));
    }

    @Test
    void 관리자만_볼_수_있다() throws Exception {
        mvc.perform(get(STOCKS)).andExpect(status().isUnauthorized());

        session = testLogin.loginOnly(Role.CUSTOMER);
        list("").andExpect(status().isForbidden());
    }

    private long statementsForList() throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        list("").andExpect(status().isOk());
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }

    /** @return 옵션 ID */
    private long stock(long productId, Size size, int onHand, int reserved) {
        long variantId = testCatalog.variantId(productId, size);
        jdbc.update("update stock set on_hand = ?, reserved = ? where variant_id = ?", onHand, reserved, variantId);
        return variantId;
    }

    private static ProductDetails named(String name) {
        return new ProductDetails(name, "설명", 5000, null, TestCatalog.TRAINING_TOPS, null, false, null, null, null);
    }

    private static ResultMatcher variantIds(long... ids) {
        return jsonPath("$.items[*].variantId").value(contains(toIntegers(ids)));
    }

    private static ResultMatcher productIds(long... ids) {
        return jsonPath("$.items[*].productId").value(containsInAnyOrder(toIntegers(ids)));
    }

    private static Integer[] toIntegers(long... ids) {
        return Arrays.stream(ids).mapToObj(id -> (int) id).toArray(Integer[]::new);
    }

    private static ResultMatcher available(Integer... quantities) {
        return jsonPath("$.items[*].available").value(contains(quantities));
    }

    private static ResultMatcher totalCount(int count) {
        return jsonPath("$.totalCount").value(count);
    }

    private ResultActions list(String query, Object... variables) throws Exception {
        return mvc.perform(get(STOCKS + query, variables).cookie(session.cookie()));
    }
}
