package com.notrevefc.store.catalog;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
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
import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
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

@IntegrationTest
class BadgeAdminTest {

    private static final String BADGES = "/api/admin/badges";
    private static final String PRODUCTS = "/api/admin/products";
    private static final String SEASON = "2026-27";
    private static final String LEAGUE = "리그 배지";
    private static final String LEAGUE_CAMPAIGN = "리그 + 인종차별 반대 배지";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    private Session session;

    @BeforeEach
    void 상품과_배지를_비우고_관리자로_로그인한다() throws Exception {
        CatalogTables.clear(jdbc);
        session = testLogin.loginOnly(Role.ADMIN);
    }

    @Test
    void 시즌별_배지를_관리한다() throws Exception {
        add(SEASON, " " + LEAGUE + " ", 700).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.season").value(SEASON))
                .andExpect(jsonPath("$.name").value(LEAGUE))
                .andExpect(jsonPath("$.price").value(700));
        long campaign = addedId(SEASON, LEAGUE_CAMPAIGN, 1100);
        addedId("2025-26", "지난 시즌 배지", 600);

        change(campaign, LEAGUE_CAMPAIGN, 1200).andExpect(status().isOk())
                .andExpect(jsonPath("$.season").value(SEASON))
                .andExpect(jsonPath("$.price").value(1200));
        list("?season=" + SEASON).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name").value(contains(LEAGUE, LEAGUE_CAMPAIGN)))
                .andExpect(jsonPath("$[*].price").value(contains(700, 1200)));

        remove(campaign).andExpect(status().isNoContent());
        list("?season=" + SEASON).andExpect(jsonPath("$[*].name").value(contains(LEAGUE)));
        for (ResultActions result : List.of(remove(campaign), change(campaign, "배지", 700))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BADGE_NOT_FOUND"));
        }
    }

    @Test
    void 같은_시즌에_같은_이름은_등록할_수_없다() throws Exception {
        addedId(SEASON, LEAGUE, 700);
        long other = addedId(SEASON, LEAGUE_CAMPAIGN, 1200);

        for (ResultActions result : List.of(add(SEASON, LEAGUE, 500), change(other, LEAGUE, 500))) {
            result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BADGE_NAME_DUPLICATED"));
        }
        add("2025-26", LEAGUE, 700).andExpect(status().isCreated());
    }

    @ParameterizedTest
    @CsvSource({"2026-28, 배지, 700, season", "2026-27, ' ', 700, name", "2026-27, 배지, 0, price",
            "2026-27, 배지, 10001, price"})
    void 잘못된_배지_입력은_거절한다(String season, String name, int price, String field) throws Exception {
        add(season, name, price).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(field)));
    }

    @Test
    void 배지_이름은_50자까지다() throws Exception {
        add(SEASON, "가".repeat(50), 700).andExpect(status().isCreated());
        add(SEASON, "가".repeat(51), 700).andExpect(status().isBadRequest());
        send(post(BADGES), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("season", "name", "price")));
        list("").andExpect(status().isBadRequest());
    }

    @Test
    void 유니폼에_배지_두_종류를_연결하고_교체한다() throws Exception {
        long league = addedId(SEASON, LEAGUE, 700);
        long campaign = addedId(SEASON, LEAGUE_CAMPAIGN, 1200);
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
        long league = addedId(SEASON, LEAGUE, 700);

        link(kitId(null), league).andExpect(status().isOk()).andExpect(jsonPath("$.badges.length()").value(1));
    }

    @Test
    void 다른_시즌이나_유니폼이_아닌_상품에는_연결할_수_없다() throws Exception {
        long league = addedId(SEASON, LEAGUE, 700);
        long old = addedId("2025-26", LEAGUE, 600);
        long kit = kitId(1500);
        link(kit, league);
        long scarf = createdProductId("""
                {"name": "머플러", "description": "머플러", "price": 1500, "categories": ["ACCESSORY"],
                 "sizes": ["ONE_SIZE"]}
                """);

        for (ResultActions result : List.of(link(kit, league, old), link(scarf, league))) {
            result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BADGE_NOT_ALLOWED"));
        }
        product(kit).andExpect(jsonPath("$.badges[*].id").value(contains((int) league)));
    }

    @Test
    void 없는_배지나_상품은_연결할_수_없다() throws Exception {
        long league = addedId(SEASON, LEAGUE, 700);
        long kit = kitId(1500);
        link(kit, league);

        link(kit, 999_999).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BADGE_NOT_FOUND"));
        product(kit).andExpect(jsonPath("$.badges[*].id").value(contains((int) league)));
        link(999_999, league).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void 연결된_배지는_삭제할_수_없다() throws Exception {
        long league = addedId(SEASON, LEAGUE, 700);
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
            long badge = addedId(SEASON, "배지 " + i, 700);
            AtomicInteger turn = new AtomicInteger();

            List<Integer> statuses = Concurrently.send(2,
                    () -> turn.getAndIncrement() == 0 ? link(kit, badge) : remove(badge));

            // 연결이 먼저면 삭제가 409, 삭제가 먼저면 연결이 404다.
            assertThat(statuses.stream().sorted().toList()).isIn(List.of(200, 409), List.of(204, 404));
            link(kit);
        }
    }

    @Test
    void 배지가_연결된_상품은_시즌을_바꿀_수_없다() throws Exception {
        long league = addedId(SEASON, LEAGUE, 700);
        long kit = kitId(1500);
        link(kit, league);

        for (String body : List.of(
                kit("홈", "2025-26", 1500, false),
                "{\"name\": \"홈\", \"description\": \"홈\", \"price\": 8000, \"categories\": [\"MEN\"]}")) {
            changeProduct(kit, body).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("BADGE_SEASON_MISMATCH"));
        }
        changeProduct(kit, kit("새 이름", SEASON, null, false)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 이름"))
                .andExpect(jsonPath("$.badges.length()").value(1));

        link(kit);
        changeProduct(kit, kit("홈", "2025-26", 1500, false)).andExpect(status().isOk());
    }

    @Test
    void 같은_배지를_동시에_등록하면_한_건만_성공한다() throws Exception {
        List<Integer> statuses = Concurrently.send(5, () -> add(SEASON, LEAGUE, 700));

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(4);
    }

    private static String kit(String name, String season, Integer markingPrice, boolean withSizes) {
        return """
                {"name": "%s", "description": "홈", "price": 8000, "categories": ["KIT"], "season": "%s",
                 "kitType": "HOME", "markingPrice": %s%s}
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

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(BADGES + query).cookie(session.cookie()));
    }

    private ResultActions add(String season, String name, int price) throws Exception {
        return send(post(BADGES), """
                {"season": "%s", "name": "%s", "price": %d}
                """.formatted(season, name, price));
    }

    private long addedId(String season, String name, int price) throws Exception {
        return id(add(season, name, price).andExpect(status().isCreated()));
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
