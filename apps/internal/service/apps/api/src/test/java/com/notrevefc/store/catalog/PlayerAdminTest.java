package com.notrevefc.store.catalog;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.TestLogin;
import com.notrevefc.store.TestLogin.Session;
import com.notrevefc.store.member.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@IntegrationTest
class PlayerAdminTest {

    private static final String PLAYERS = "/api/admin/players";
    private static final String SEASON = "2026-27";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    private Session session;

    @BeforeEach
    void 선수를_비우고_관리자로_로그인한다() throws Exception {
        jdbc.update("delete from player");
        session = testLogin.loginOnly(Role.ADMIN);
    }

    @Test
    void 시즌별로_번호순으로_조회한다() throws Exception {
        add(SEASON, "HARPER", 9).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.season").value(SEASON))
                .andExpect(jsonPath("$.name").value("HARPER"))
                .andExpect(jsonPath("$.number").value(9));
        addedId(SEASON, "STONE", 1);
        addedId("2025-26", "OLDMAN", 5);

        list("?season=" + SEASON).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name").value(contains("STONE", "HARPER")))
                .andExpect(jsonPath("$[*].number").value(contains(1, 9)));
    }

    @Test
    void 같은_시즌에_같은_번호는_등록할_수_없다() throws Exception {
        addedId(SEASON, "HARPER", 9);
        long other = addedId(SEASON, "STONE", 1);

        expectNumberDuplicated(add(SEASON, "REED", 9));
        expectNumberDuplicated(change(other, "STONE", 9));
        add("2025-26", "REED", 9).andExpect(status().isCreated());

        list("?season=" + SEASON).andExpect(jsonPath("$[*].number").value(contains(1, 9)));
    }

    @Test
    void 같은_번호를_동시에_등록하면_한_건만_성공한다() throws Exception {
        List<Integer> statuses = Concurrently.send(5, () -> add(SEASON, "HARPER", 9));

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(4);
    }

    @ParameterizedTest
    @ValueSource(strings = {"O'NEIL", "SMITH-JONES", "VAN DIJKE", "ABCDEFGHIJKLMNOPQRST", " HARPER "})
    void 규칙에_맞는_이름을_저장한다(String name) throws Exception {
        add(SEASON, name, 9).andExpect(status().isCreated()).andExpect(jsonPath("$.name").value(name.strip()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"harper", "하퍼", "HARPER9", "ABCDEFGHIJKLMNOPQRSTU", "  ", "-", "É"})
    void 규칙에_어긋난_이름은_거절한다(String name) throws Exception {
        add(SEASON, name, 9).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains("name")));
    }

    @Test
    void 번호는_1부터_99까지다() throws Exception {
        long id = addedId(SEASON, "HARPER", 1);
        add(SEASON, "STONE", 99).andExpect(status().isCreated());

        for (int number : List.of(0, 100)) {
            add(SEASON, "REED", number).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[*].field").value(contains("number")));
            change(id, "HARPER", number).andExpect(status().isBadRequest());
        }
    }

    @Test
    void 빠진_입력은_항목별로_알려준다() throws Exception {
        send(post(PLAYERS), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("season", "name", "number")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?season=", "?season=2026-28"})
    void 시즌이_없거나_잘못되면_조회할_수_없다(String query) throws Exception {
        list(query).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains("season")));
    }

    @Test
    void 선수를_수정하고_삭제한다() throws Exception {
        long id = addedId(SEASON, "HARPER", 9);

        change(id, "HARPER-REED", 10).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.season").value(SEASON))
                .andExpect(jsonPath("$.name").value("HARPER-REED"))
                .andExpect(jsonPath("$.number").value(10));
        change(id, "HARPER", 10).andExpect(status().isOk());
        list("?season=" + SEASON).andExpect(jsonPath("$[*].name").value(contains("HARPER")));

        remove(id).andExpect(status().isNoContent());
        for (ResultActions result : List.of(remove(id), change(id, "HARPER", 9))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
        }
    }

    private void expectNumberDuplicated(ResultActions result) throws Exception {
        result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAYER_NUMBER_DUPLICATED"));
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(PLAYERS + query).cookie(session.cookie()));
    }

    private ResultActions add(String season, String name, int number) throws Exception {
        return send(post(PLAYERS), """
                {"season": "%s", "name": "%s", "number": %d}
                """.formatted(season, name, number));
    }

    private long addedId(String season, String name, int number) throws Exception {
        String body = add(season, name, number).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    private ResultActions change(long id, String name, int number) throws Exception {
        return send(put(PLAYERS + "/" + id), """
                {"name": "%s", "number": %d}
                """.formatted(name, number));
    }

    private ResultActions remove(long id) throws Exception {
        return mvc.perform(delete(PLAYERS + "/" + id).with(csrfCookie()).cookie(session.cookie()));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.with(csrfCookie()).cookie(session.cookie())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
