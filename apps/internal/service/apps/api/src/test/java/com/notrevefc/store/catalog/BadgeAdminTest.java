package com.notrevefc.store.catalog;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestLogin;
import com.notrevefc.store.TestLogin.Session;
import com.notrevefc.store.member.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class BadgeAdminTest {

    private static final String BADGES = "/api/admin/badges";
    private static final String PRODUCTS = "/api/admin/products";
    private static final String SEASON = "2026-27";
    private static final String LEAGUE = "Reimerp League Player";
    private static final String LEAGUE_CAMPAIGN = "RL Player And No Room For Racism";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    @Autowired
    TransactionTemplate transaction;

    private Session session;

    @BeforeEach
    void 상품과_배지를_비우고_관리자로_로그인한다() throws Exception {
        StoreTables.clear(jdbc);
        session = testLogin.loginOnly(Role.ADMIN);
    }

    @Test
    void 배지를_관리한다() throws Exception {
        add(" " + LEAGUE + " ", 700).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value(LEAGUE))
                .andExpect(jsonPath("$.price").value(700));
        long campaign = addedId(LEAGUE_CAMPAIGN, 1100);

        change(campaign, LEAGUE_CAMPAIGN, 1200).andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(1200));
        list().andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name").value(contains(LEAGUE, LEAGUE_CAMPAIGN)))
                .andExpect(jsonPath("$[*].price").value(contains(700, 1200)));

        remove(campaign).andExpect(status().isNoContent());
        list().andExpect(jsonPath("$[*].name").value(contains(LEAGUE)));
        for (ResultActions result : List.of(remove(campaign), change(campaign, "배지", 700))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BADGE_NOT_FOUND"));
        }
    }

    @Test
    void 같은_이름은_등록할_수_없다() throws Exception {
        addedId(LEAGUE, 700);
        long other = addedId(LEAGUE_CAMPAIGN, 1200);

        for (ResultActions result : List.of(add(LEAGUE, 500), change(other, LEAGUE, 500))) {
            result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BADGE_NAME_DUPLICATED"));
        }
    }

    @ParameterizedTest
    @CsvSource({"' ', 700, name", "배지, 0, price", "배지, 10001, price"})
    void 잘못된_배지_입력은_거절한다(String name, int price, String field) throws Exception {
        add(name, price).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(field)));
    }

    @Test
    void 배지_이름은_50자까지다() throws Exception {
        add("가".repeat(50), 700).andExpect(status().isCreated());
        add("가".repeat(51), 700).andExpect(status().isBadRequest());
        send(post(BADGES), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "price")));
    }

    @Test
    void 유니폼에_배지_두_종류를_연결하고_교체한다() throws Exception {
        long league = addedId(LEAGUE, 700);
        long campaign = addedId(LEAGUE_CAMPAIGN, 1200);
        long kit = kitId(1500);

        product(kit).andExpect(jsonPath("$.badges").value(empty()));
        link(kit, campaign, league).andExpect(status().isOk())
                .andExpect(jsonPath("$.badges[*].id").value(contains((int) league, (int) campaign)))
                .andExpect(jsonPath("$.badges[*].name").value(contains(LEAGUE, LEAGUE_CAMPAIGN)))
                .andExpect(jsonPath("$.badges[*].price").value(contains(700, 1200)));
        link(kit, campaign).andExpect(jsonPath("$.badges[*].id").value(contains((int) campaign)));
        link(kit).andExpect(status().isOk()).andExpect(jsonPath("$.badges").value(empty()));
        send(put(PRODUCTS + "/" + kit + "/badges"), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(contains("badgeIds")));
    }

    @Test
    void 이름_번호_마킹이_안_되는_유니폼에도_배지를_연결한다() throws Exception {
        long league = addedId(LEAGUE, 700);

        link(kitId(null), league).andExpect(status().isOk()).andExpect(jsonPath("$.badges.length()").value(1));
    }

    @Test
    void 유니폼_셔츠가_아닌_상품에는_연결할_수_없다() throws Exception {
        long league = addedId(LEAGUE, 700);
        long scarf = createdProductId("""
                {"name": "머플러", "description": "머플러", "price": 1500, "categoryId": 17, "clearance": false,
                 "sizes": ["ONE_SIZE"]}
                """);
        long socks = createdProductId("""
                {"name": "양말", "description": "양말", "price": 1500, "categoryId": 3, "clearance": false,
                 "season": "2026-27", "kitType": "HOME", "sizes": ["ONE_SIZE"]}
                """);

        for (long product : List.of(scarf, socks)) {
            link(product, league).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("BADGE_NOT_ALLOWED"));
            product(product).andExpect(jsonPath("$.badges").value(empty()));
        }
    }

    @Test
    void 없는_배지나_상품은_연결할_수_없다() throws Exception {
        long league = addedId(LEAGUE, 700);
        long kit = kitId(1500);
        link(kit, league);

        link(kit, 999_999).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BADGE_NOT_FOUND"));
        product(kit).andExpect(jsonPath("$.badges[*].id").value(contains((int) league)));
        link(999_999, league).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void 연결된_배지는_삭제할_수_없다() throws Exception {
        long league = addedId(LEAGUE, 700);
        long kit = kitId(1500);
        link(kit, league);

        remove(league).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BADGE_IN_USE"));
        product(kit).andExpect(jsonPath("$.badges.length()").value(1));

        link(kit);
        remove(league).andExpect(status().isNoContent());
    }

    @Test
    void 연결과_삭제가_겹쳐도_서버_오류가_나지_않는다() throws Exception {
        long kit = kitId(1500);
        for (int i = 0; i < 10; i++) {
            long badge = addedId("배지 " + i, 700);
            AtomicInteger turn = new AtomicInteger();

            List<Integer> statuses = Concurrently.send(2,
                    () -> turn.getAndIncrement() == 0 ? link(kit, badge) : remove(badge));

            // 연결이 먼저면 삭제가 409, 삭제가 먼저면 연결이 404다.
            assertThat(statuses.stream().sorted().toList()).isIn(List.of(200, 409), List.of(204, 404));
            link(kit);
        }
    }

    @Test
    void 배지가_연결된_상품은_다른_유형의_카테고리로_옮길_수_없다() throws Exception {
        long league = addedId(LEAGUE, 700);
        long kit = kitId(1500);
        link(kit, league);

        String shorts = """
                {"name": "홈", "description": "홈", "price": 8000, "categoryId": 2, "clearance": false,
                 "season": "2026-27", "kitType": "HOME"}
                """;

        changeProduct(kit, shorts).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BADGE_STILL_LINKED"));
        changeProduct(kit, kit("새 이름", "2025-26", null, false)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 이름"))
                .andExpect(jsonPath("$.badges.length()").value(1));

        link(kit);
        changeProduct(kit, shorts).andExpect(status().isOk());
    }

    @Test
    void 같은_배지를_동시에_등록하면_한_건만_성공한다() throws Exception {
        List<Integer> statuses = Concurrently.send(5, () -> add(LEAGUE, 700));

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(4);
    }

    /** 차례로 처리하지 않으면 두 배지의 이름을 동시에 맞바꿀 때 드물게 교착이 생긴다. */
    @Test
    void 배지_변경은_차례로_처리한다() throws Exception {
        long league = addedId(LEAGUE, 700);
        long campaign = addedId(LEAGUE_CAMPAIGN, 1200);

        try (var executor = Executors.newFixedThreadPool(3)) {
            List<Future<ResultActions>> requests = transaction.execute(status -> {
                jdbc.queryForObject("select id from badge_list for update", Integer.class);
                List<Future<ResultActions>> waiting = List.of(
                        executor.submit(() -> change(league, LEAGUE, 800)),
                        executor.submit(() -> add("No Room For Racism", 500)),
                        executor.submit(() -> remove(campaign)));
                for (Future<ResultActions> request : waiting) {
                    assertThatThrownBy(() -> request.get(500, TimeUnit.MILLISECONDS))
                            .isInstanceOf(TimeoutException.class);
                }
                return waiting;
            });

            requests.get(0).get().andExpect(status().isOk());
            requests.get(1).get().andExpect(status().isCreated());
            requests.get(2).get().andExpect(status().isNoContent());
        }

        list().andExpect(jsonPath("$[*].name").value(contains(LEAGUE, "No Room For Racism")))
                .andExpect(jsonPath("$[*].price").value(contains(800, 500)));
    }

    private static String kit(String name, String season, Integer markingPrice, boolean withSizes) {
        return """
                {"name": "%s", "description": "홈", "price": 8000, "categoryId": 1, "clearance": false,
                 "season": "%s", "kitType": "HOME", "markingPrice": %s%s}
                """.formatted(name, season, markingPrice, withSizes ? ", \"sizes\": [\"M\"]" : "");
    }

    private long kitId(Integer markingPrice) throws Exception {
        return createdProductId(kit("홈", SEASON, markingPrice, true));
    }

    private long createdProductId(String body) throws Exception {
        return id(send(post(PRODUCTS), body).andExpect(status().isCreated()));
    }

    private ResultActions product(long id) throws Exception {
        return mvc.perform(get(PRODUCTS + "/" + id).cookie(session.cookie()));
    }

    private ResultActions changeProduct(long id, String body) throws Exception {
        return send(put(PRODUCTS + "/" + id), body);
    }

    private ResultActions link(long productId, long... badgeIds) throws Exception {
        return send(put(PRODUCTS + "/" + productId + "/badges"), """
                {"badgeIds": %s}
                """.formatted(Arrays.toString(badgeIds)));
    }

    private ResultActions list() throws Exception {
        return mvc.perform(get(BADGES).cookie(session.cookie()));
    }

    private ResultActions add(String name, int price) throws Exception {
        return send(post(BADGES), """
                {"name": "%s", "price": %d}
                """.formatted(name, price));
    }

    private long addedId(String name, int price) throws Exception {
        return id(add(name, price).andExpect(status().isCreated()));
    }

    private ResultActions change(long id, String name, int price) throws Exception {
        return send(put(BADGES + "/" + id), """
                {"name": "%s", "price": %d}
                """.formatted(name, price));
    }

    private ResultActions remove(long id) throws Exception {
        return mvc.perform(delete(BADGES + "/" + id).with(csrfCookie()).cookie(session.cookie()));
    }

    private static long id(ResultActions result) throws Exception {
        return JsonPath.<Number>read(result.andReturn().getResponse().getContentAsString(), "$.id").longValue();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.with(csrfCookie()).cookie(session.cookie())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
