package com.notrevefc.store.catalog;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestLogin;
import com.notrevefc.store.TestLogin.Session;
import com.notrevefc.store.member.Role;
import jakarta.persistence.EntityManagerFactory;
import net.minidev.json.JSONObject;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class ProductAdminTest {

    private static final String PRODUCTS = "/api/admin/products";
    private static final long SCARVES = 17;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    private Session session;

    @BeforeEach
    void 상품을_비우고_관리자로_로그인한다() throws Exception {
        StoreTables.clear(jdbc);
        session = testLogin.loginOnly(Role.ADMIN);
    }

    @Test
    void 상품을_등록하면_준비_중이고_사이즈별_재고는_0이다() throws Exception {
        create(kit(Map.of("sizes", List.of("S", "M")))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.name").value("홈 레플리카"))
                .andExpect(jsonPath("$.description").value("2026-27 홈 유니폼"))
                .andExpect(jsonPath("$.price").value(8000))
                .andExpect(jsonPath("$.salePrice").value(nullValue()))
                .andExpect(jsonPath("$.category.id").value(1))
                .andExpect(jsonPath("$.category.group").value("KITS"))
                .andExpect(jsonPath("$.category.name").value("Shirts"))
                .andExpect(jsonPath("$.category.productType").value("KIT_SHIRT"))
                .andExpect(jsonPath("$.audience").value("MEN"))
                .andExpect(jsonPath("$.clearance").value(false))
                .andExpect(jsonPath("$.season").value("2026-27"))
                .andExpect(jsonPath("$.kitType").value("HOME"))
                .andExpect(jsonPath("$.markingPrice").value(1500))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.variants[*].size").value(contains("S", "M")))
                .andExpect(jsonPath("$.variants[*].onHand").value(contains(0, 0)))
                .andExpect(jsonPath("$.variants[*].reserved").value(contains(0, 0)))
                .andExpect(jsonPath("$.variants[*].available").value(contains(0, 0)));

        assertThat(jdbc.queryForList("select variant_id from stock", Long.class))
                .containsExactlyInAnyOrderElementsOf(jdbc.queryForList("select id from product_variant", Long.class))
                .hasSize(2);
    }

    @Test
    void 사이즈는_정해진_순서로_보여준다() throws Exception {
        long id = createdId(kit(Map.of("sizes", List.of("XL", "S", "M"))));

        detail(id).andExpect(jsonPath("$.variants[*].size").value(contains("S", "M", "XL")));
    }

    @Test
    void 상품_정보를_수정한다() throws Exception {
        long id = createdId(kit(Map.of()));
        changeStatus(id, "ON_SALE");

        change(id, scarf(Map.of())).andExpect(status().isOk());

        detail(id).andExpect(jsonPath("$.name").value("머플러"))
                .andExpect(jsonPath("$.price").value(1500))
                .andExpect(jsonPath("$.category.name").value("Scarves & Gloves"))
                .andExpect(jsonPath("$.audience").value(nullValue()))
                .andExpect(jsonPath("$.season").value(nullValue()))
                .andExpect(jsonPath("$.kitType").value(nullValue()))
                .andExpect(jsonPath("$.markingPrice").value(nullValue()))
                .andExpect(jsonPath("$.status").value("ON_SALE"))
                .andExpect(jsonPath("$.variants[*].size").value(contains("M")));
    }

    @Test
    void 수정할_때_사이즈를_보내면_거절한다() throws Exception {
        long id = createdId(kit(Map.of()));

        change(id, scarf(Map.of("sizes", List.of("S")))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(contains("sizes")));
    }

    @Test
    void 할인가를_넣고_뺀다() throws Exception {
        long id = createdId(kit(Map.of("salePrice", 4000)));
        detail(id).andExpect(jsonPath("$.price").value(8000)).andExpect(jsonPath("$.salePrice").value(4000));
        assertThat(sellingPrice(id)).isEqualTo(4000);

        change(id, withoutSizes(kit(Map.of()))).andExpect(status().isOk())
                .andExpect(jsonPath("$.salePrice").value(nullValue()));
        assertThat(sellingPrice(id)).isEqualTo(8000);
    }

    @Test
    void 할인가는_정가보다_낮아야_한다() throws Exception {
        for (int salePrice : List.of(8000, 8001)) {
            create(kit(Map.of("salePrice", salePrice))).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SALE_PRICE_INVALID"));
        }
        long id = createdId(kit(Map.of("salePrice", 7999)));

        change(id, withoutSizes(kit(Map.of("price", 7000, "salePrice", 7999)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SALE_PRICE_INVALID"));
        detail(id).andExpect(jsonPath("$.price").value(8000));
    }

    @Test
    void 사이즈를_추가하면_재고_행도_생긴다() throws Exception {
        long id = createdId(kit(Map.of()));

        addSize(id, "S").andExpect(status().isCreated())
                .andExpect(jsonPath("$.variants[*].size").value(contains("S", "M")))
                .andExpect(jsonPath("$.variants[*].onHand").value(contains(0, 0)));

        assertThat(jdbc.queryForObject("select count(*) from stock", Integer.class)).isEqualTo(2);
    }

    @Test
    void 이미_있는_사이즈는_추가할_수_없다() throws Exception {
        long id = createdId(kit(Map.of()));

        addSize(id, "M").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SIZE_DUPLICATED"));
    }

    @Test
    void 같은_사이즈를_동시에_추가하면_한_건만_성공한다() throws Exception {
        long id = createdId(kit(Map.of()));

        List<Integer> statuses = Concurrently.send(5, () -> addSize(id, "S"));

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(4);
        assertThat(jdbc.queryForObject("select count(*) from stock", Integer.class)).isEqualTo(2);
    }

    @Test
    void 유니폼은_시즌과_종류가_필요하다() throws Exception {
        for (Map<String, Object> product : List.of(
                without(kit(Map.of()), "season"),
                without(kit(Map.of()), "kitType"),
                scarf(Map.of("season", "2026-27")),
                scarf(Map.of("kitType", "HOME")))) {
            product.put("sizes", List.of("M"));
            create(product).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("KIT_INFO_INVALID"));
        }
        assertThat(jdbc.queryForObject("select count(*) from product", Integer.class)).isZero();
    }

    @ParameterizedTest
    @CsvSource({"2026-27, 201", "2099-00, 201", "2026-28, 400", "2026-26, 400", "26-27, 400", "2026/27, 400", "'', 400"})
    void 시즌은_이어지는_두_해여야_한다(String season, int expected) throws Exception {
        ResultActions result = create(kit(Map.of("season", season))).andExpect(status().is(expected));

        if (expected == 400) {
            result.andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.errors[*].field").value(contains("season")));
        }
    }

    @Test
    void 유니폼_셔츠가_아니면_마킹할_수_없다() throws Exception {
        for (Map<String, Object> product : List.of(
                scarf(Map.of("markingPrice", 1500, "sizes", List.of("ONE_SIZE"))),
                kit(Map.of("categoryId", TestCatalog.KIT_SHORTS)),
                kit(Map.of("categoryId", TestCatalog.KIT_SOCKS)))) {
            create(product).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("MARKING_NOT_ALLOWED"));
        }
    }

    @Test
    void 반바지와_양말도_시즌과_종류가_필요하다() throws Exception {
        for (long category : List.of(TestCatalog.KIT_SHORTS, TestCatalog.KIT_SOCKS)) {
            Map<String, Object> product = without(kit(Map.of("categoryId", category)), "markingPrice");
            create(product).andExpect(status().isCreated());
            create(without(product, "season")).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("KIT_INFO_INVALID"));
        }
    }

    @Test
    void 카테고리를_바꿀_때도_규칙을_검사한다() throws Exception {
        long id = createdId(kit(Map.of()));
        Map<String, Object> shorts = withoutSizes(kit(Map.of("categoryId", TestCatalog.KIT_SHORTS)));

        change(id, shorts).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MARKING_NOT_ALLOWED"));
        detail(id).andExpect(jsonPath("$.category.name").value("Shirts"));

        change(id, without(shorts, "markingPrice")).andExpect(status().isOk())
                .andExpect(jsonPath("$.category.name").value("Shorts"));
    }

    @Test
    void 없는_카테고리는_고를_수_없다() throws Exception {
        long id = createdId(kit(Map.of()));
        Map<String, Object> product = kit(Map.of("categoryId", 999_999));

        create(product).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
        change(id, withoutSizes(product)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
    }

    @Test
    void 클리어런스에는_할인가가_필요하다() throws Exception {
        create(kit(Map.of("clearance", true))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CLEARANCE_SALE_PRICE_REQUIRED"));
        long id = createdId(kit(Map.of("clearance", true, "salePrice", 4000)));

        change(id, withoutSizes(kit(Map.of("clearance", true)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CLEARANCE_SALE_PRICE_REQUIRED"));
        detail(id).andExpect(jsonPath("$.clearance").value(true)).andExpect(jsonPath("$.salePrice").value(4000));

        change(id, withoutSizes(kit(Map.of()))).andExpect(status().isOk())
                .andExpect(jsonPath("$.clearance").value(false))
                .andExpect(jsonPath("$.salePrice").value(nullValue()));
    }

    /** 할인 상품이 모두 클리어런스인 것은 아니다. */
    @Test
    void 할인해도_클리어런스가_되지_않는다() throws Exception {
        detail(createdId(kit(Map.of("salePrice", 4000)))).andExpect(jsonPath("$.clearance").value(false));
    }

    @Test
    void 정해진_상태로만_바꿀_수_있다() throws Exception {
        long id = createdId(kit(Map.of()));

        rejectStatus(id, "DRAFT", "STOPPED");
        changeStatus(id, "ON_SALE").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ON_SALE"));
        rejectStatus(id, "DRAFT", "ON_SALE");
        changeStatus(id, "STOPPED").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("STOPPED"));
        rejectStatus(id, "DRAFT", "STOPPED");
        changeStatus(id, "ON_SALE").andExpect(status().isOk());
    }

    @Test
    void 잘못된_입력은_항목별로_알려준다() throws Exception {
        rejectField("name", "  ");
        rejectField("name", "가".repeat(101));
        rejectField("description", "  ");
        rejectField("description", "가".repeat(2001));
        rejectField("price", 0);
        rejectField("price", 1_000_001);
        rejectField("salePrice", 0);
        rejectField("sizes", List.of());
        rejectField("markingPrice", 0);
        rejectField("markingPrice", 10_001);

        create(Map.of()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(
                        containsInAnyOrder("name", "description", "price", "categoryId", "clearance", "sizes")));
        create(kit(Map.of("sizes", List.of("HUGE")))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    /** 파운드로 보낸 금액이 1/100로 저장되지 않게 한다. */
    @Test
    void 소수_금액은_버림하지_않고_거절한다() throws Exception {
        for (String field : List.of("price", "salePrice", "markingPrice")) {
            create(kit(Map.of(field, 79.99))).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }
        assertThat(jdbc.queryForObject("select count(*) from product", Integer.class)).isZero();
    }

    @Test
    void 상태를_숫자로_보내면_거절한다() throws Exception {
        long id = createdId(kit(Map.of()));

        send(put(PRODUCTS + "/" + id + "/status"), Map.of("status", 1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        detail(id).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void 경계값까지는_저장한다() throws Exception {
        create(kit(Map.of("name", "가".repeat(100), "description", "가".repeat(2000), "price", 1_000_000,
                "salePrice", 1, "markingPrice", 10_000))).andExpect(status().isCreated());
    }

    @Test
    void 관리자_목록은_모든_상태를_보여주고_상태와_이름으로_거른다() throws Exception {
        long draft = createdId(kit(Map.of("name", "홈 100% 면")));
        long onSale = createdId(kit(Map.of("name", "HOME", "salePrice", 4000)));
        long stopped = createdId(kit(Map.of("name", "원정")));
        changeStatus(onSale, "ON_SALE");
        changeStatus(stopped, "ON_SALE");
        changeStatus(stopped, "STOPPED");

        list("").andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains((int) stopped, (int) onSale, (int) draft)))
                .andExpect(jsonPath("$.items[1].name").value("HOME"))
                .andExpect(jsonPath("$.items[1].price").value(8000))
                .andExpect(jsonPath("$.items[1].salePrice").value(4000))
                .andExpect(jsonPath("$.items[1].status").value("ON_SALE"))
                .andExpect(jsonPath("$.items[1].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.totalCount").value(3));
        list("?status=DRAFT").andExpect(jsonPath("$.items[*].id").value(contains((int) draft)));
        list("?q= home ").andExpect(jsonPath("$.items[*].id").value(contains((int) onSale)));
        list("?q={q}", "%").andExpect(jsonPath("$.items[*].id").value(contains((int) draft)));
        list("?q=  ").andExpect(jsonPath("$.totalCount").value(3));
        list("?page=1&pageSize=2").andExpect(jsonPath("$.items[*].id").value(contains((int) draft)));
    }

    @Test
    void 관리자_목록에_사진과_카테고리와_재고가_보인다() throws Exception {
        long withoutImage = createdId(scarf(Map.of("sizes", List.of("ONE_SIZE"))));
        jdbc.update("delete from product_image where product_id = ?", withoutImage);
        long id = createdId(kit(Map.of("sizes", List.of("S", "M"))));
        jdbc.update("insert into product_image (product_id, file_name, sort_order) values (?, 'first.png', -1)", id);
        changeStock(id, "S", 10, 2);
        changeStock(id, "M", 5, 0);

        list("").andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains((int) id, (int) withoutImage)))
                .andExpect(jsonPath("$.items[*].imageUrl").value(contains("/images/first.png", null)))
                .andExpect(jsonPath("$.items[*].category.name").value(contains("Shirts", "Scarves & Gloves")))
                .andExpect(jsonPath("$.items[*].category.group").value(contains("KITS", "ACCESSORIES")))
                .andExpect(jsonPath("$.items[*].available").value(contains(13, 0)));
    }

    @Test
    void 상품이_늘어도_관리자_목록의_쿼리_수가_같다() throws Exception {
        // 카테고리를 상품마다 조회하면 드러나도록 서로 다른 카테고리에 넣는다.
        List<Long> categoryIds = jdbc.queryForList(
                "select id from category where product_type = 'GENERAL' order by id limit 20", Long.class);
        assertThat(categoryIds).hasSize(20);
        for (long categoryId : categoryIds.subList(0, 2)) {
            createdId(scarf(Map.of("categoryId", categoryId, "sizes", List.of("M"))));
        }
        long few = statementsForList();
        for (long categoryId : categoryIds.subList(2, 20)) {
            createdId(scarf(Map.of("categoryId", categoryId, "sizes", List.of("M"))));
        }

        assertThat(statementsForList()).isEqualTo(few).isPositive();
    }

    @ParameterizedTest
    @ValueSource(strings = {"status=NONE", "page=-1", "pageSize=61"})
    void 잘못된_목록_조건은_입력_오류다(String query) throws Exception {
        String body = list("?" + query).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(query.split("=")[0])))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("Failed to convert");
    }

    @Test
    void 긴_검색어는_거절한다() throws Exception {
        list("?q=" + "a".repeat(51)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(contains("q")));
    }

    @Test
    void 없는_상품은_404다() throws Exception {
        for (ResultActions result : List.of(
                detail(999), change(999, scarf(Map.of())), addSize(999, "S"), changeStatus(999, "ON_SALE"))) {
            result.andExpect(status().isNotFound())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        }
    }

    @Test
    void 고객은_상품을_관리할_수_없다() throws Exception {
        session = testLogin.loginOnly(Role.CUSTOMER);

        create(kit(Map.of())).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        list("").andExpect(status().isForbidden());
    }

    private static Map<String, Object> kit(Map<String, Object> overrides) {
        Map<String, Object> product = new HashMap<>(Map.of(
                "name", "홈 레플리카", "description", "2026-27 홈 유니폼", "price", 8000,
                "categoryId", TestCatalog.KIT_SHIRTS, "audience", "MEN", "clearance", false,
                "season", "2026-27", "kitType", "HOME", "markingPrice", 1500, "sizes", List.of("M")));
        product.putAll(overrides);
        return product;
    }

    /** 유니폼이 아닌 상품. 수정할 때도 쓰도록 사이즈는 넣지 않는다. */
    private static Map<String, Object> scarf(Map<String, Object> overrides) {
        Map<String, Object> product = new HashMap<>(Map.of(
                "name", "머플러", "description", "겨울용 머플러", "price", 1500,
                "categoryId", SCARVES, "clearance", false));
        product.putAll(overrides);
        return product;
    }

    private static Map<String, Object> without(Map<String, Object> product, String field) {
        product.remove(field);
        return product;
    }

    private static Map<String, Object> withoutSizes(Map<String, Object> product) {
        return without(product, "sizes");
    }

    private void rejectField(String field, Object value) throws Exception {
        create(kit(Map.of(field, value))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(field)));
    }

    private void rejectStatus(long id, String... statuses) throws Exception {
        for (String status : statuses) {
            changeStatus(id, status).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PRODUCT_STATUS_NOT_CHANGEABLE"));
        }
    }

    private ResultActions create(Map<String, Object> product) throws Exception {
        return send(post(PRODUCTS), product);
    }

    private long createdId(Map<String, Object> product) throws Exception {
        String body = create(product).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = JsonPath.<Number>read(body, "$.id").longValue();
        StoreTables.addImage(jdbc, id);
        return id;
    }

    private ResultActions change(long id, Map<String, Object> product) throws Exception {
        return send(put(PRODUCTS + "/" + id), product);
    }

    private ResultActions addSize(long id, String size) throws Exception {
        return send(post(PRODUCTS + "/" + id + "/variants"), Map.of("size", size));
    }

    private ResultActions changeStatus(long id, String status) throws Exception {
        return send(put(PRODUCTS + "/" + id + "/status"), Map.of("status", status));
    }

    private ResultActions detail(long id) throws Exception {
        return mvc.perform(get(PRODUCTS + "/" + id).cookie(session.cookie()));
    }

    private ResultActions list(String query, Object... variables) throws Exception {
        return mvc.perform(get(PRODUCTS + query, variables).cookie(session.cookie()));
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

    private void changeStock(long productId, String size, int onHand, int reserved) {
        jdbc.update("""
                update stock set on_hand = ?, reserved = ?
                where variant_id = (select id from product_variant where product_id = ? and size = ?)
                """, onHand, reserved, productId, size);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Map<String, Object> body) throws Exception {
        return mvc.perform(request.with(csrfCookie()).cookie(session.cookie())
                .contentType(MediaType.APPLICATION_JSON).content(JSONObject.toJSONString(body)));
    }

    private int sellingPrice(long id) {
        return jdbc.queryForObject("select selling_price from product where id = ?", Integer.class, id);
    }
}
