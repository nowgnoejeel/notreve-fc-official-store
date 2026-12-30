package com.notrevefc.store.catalog;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class PlayerAdminTest {

    private static final String PLAYERS = "/api/admin/players";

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
    void 선수를_비우고_관리자로_로그인한다() throws Exception {
        StoreTables.clear(jdbc);
        session = testLogin.loginOnly(Role.ADMIN);
    }

    @Test
    void 번호순으로_조회한다() throws Exception {
        add("HARPER", 9).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("HARPER"))
                .andExpect(jsonPath("$.number").value(9));
        addedId("STONE", 1);

        list().andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name").value(contains("STONE", "HARPER")))
                .andExpect(jsonPath("$[*].number").value(contains(1, 9)));
    }

    @Test
    void 같은_번호는_등록할_수_없다() throws Exception {
        addedId("HARPER", 9);
        long other = addedId("STONE", 1);

        expectNumberDuplicated(add("REED", 9));
        expectNumberDuplicated(change(other, "STONE", 9));

        list().andExpect(jsonPath("$[*].number").value(contains(1, 9)));
    }

    @Test
    void 같은_번호를_동시에_등록하면_한_건만_성공한다() throws Exception {
        List<Integer> statuses = Concurrently.send(5, () -> add("HARPER", 9));

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(4);
    }

    /** 차례로 처리하지 않으면 두 선수의 번호를 동시에 맞바꿀 때 드물게 교착이 생긴다. */
    @Test
    void 선수_변경은_차례로_처리한다() throws Exception {
        long harper = addedId("HARPER", 7);
        long stone = addedId("STONE", 9);

        try (var executor = Executors.newFixedThreadPool(3)) {
            List<Future<ResultActions>> requests = transaction.execute(status -> {
                jdbc.queryForObject("select id from player_roster for update", Integer.class);
                List<Future<ResultActions>> waiting = List.of(
                        executor.submit(() -> change(harper, "HARPER", 8)),
                        executor.submit(() -> add("REED", 10)),
                        executor.submit(() -> remove(stone)));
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

        list().andExpect(jsonPath("$[*].name").value(contains("HARPER", "REED")))
                .andExpect(jsonPath("$[*].number").value(contains(8, 10)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"O'NEIL", "SMITH-JONES", "VAN DIJKE", "ABCDEFGHIJKLMNOPQRST", " HARPER "})
    void 규칙에_맞는_이름을_저장한다(String name) throws Exception {
        add(name, 9).andExpect(status().isCreated()).andExpect(jsonPath("$.name").value(name.strip()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"harper", "하퍼", "HARPER9", "ABCDEFGHIJKLMNOPQRSTU", "  ", "-", "É"})
    void 규칙에_어긋난_이름은_거절한다(String name) throws Exception {
        add(name, 9).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains("name")));
    }

    @Test
    void 번호는_1부터_99까지다() throws Exception {
        long id = addedId("HARPER", 1);
        add("STONE", 99).andExpect(status().isCreated());

        for (int number : List.of(0, 100)) {
            add("REED", number).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[*].field").value(contains("number")));
            change(id, "HARPER", number).andExpect(status().isBadRequest());
        }
    }

    @Test
    void 빠진_입력은_항목별로_알려준다() throws Exception {
        send(post(PLAYERS), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "number")));
    }

    @Test
    void 선수를_수정하고_삭제한다() throws Exception {
        long id = addedId("HARPER", 9);

        change(id, "HARPER-REED", 10).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("HARPER-REED"))
                .andExpect(jsonPath("$.number").value(10));
        change(id, "HARPER", 10).andExpect(status().isOk());
        list().andExpect(jsonPath("$[*].name").value(contains("HARPER")));

        remove(id).andExpect(status().isNoContent());
        for (ResultActions result : List.of(remove(id), change(id, "HARPER", 9))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
        }
    }

    private void expectNumberDuplicated(ResultActions result) throws Exception {
        result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAYER_NUMBER_DUPLICATED"));
    }

    private ResultActions list() throws Exception {
        return mvc.perform(get(PLAYERS).cookie(session.cookie()));
    }

    private ResultActions add(String name, int number) throws Exception {
        return send(post(PLAYERS), """
                {"name": "%s", "number": %d}
                """.formatted(name, number));
    }

    private long addedId(String name, int number) throws Exception {
        String body = add(name, number).andExpect(status().isCreated())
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
