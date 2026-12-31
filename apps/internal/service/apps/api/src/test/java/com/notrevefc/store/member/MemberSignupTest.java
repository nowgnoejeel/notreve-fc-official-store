package com.notrevefc.store.member;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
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

import com.notrevefc.store.IntegrationTest;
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

@IntegrationTest
class MemberSignupTest {

    private static final String PASSWORD = "password1!";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void 회원을_비운다() {
        jdbc.update("delete from member");
    }

    @Test
    void 가입하면_고객_권한으로_저장된다() throws Exception {
        signUp("fan@example.com", PASSWORD, "김팬")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("fan@example.com"))
                .andExpect(jsonPath("$.name").value("김팬"));

        Map<String, Object> member = jdbc.queryForMap("select * from member");
        assertThat(member).containsEntry("role", "CUSTOMER").containsEntry("name", "김팬");
        assertThat((String) member.get("password_hash")).startsWith("{bcrypt}");
    }

    @Test
    void 이메일은_공백을_지우고_소문자로_저장한다() throws Exception {
        signUp(" Fan@Example.com ", PASSWORD, "김팬")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("fan@example.com"));

        assertThat(jdbc.queryForObject("select email from member", String.class)).isEqualTo("fan@example.com");
    }

    @Test
    void 대소문자만_다른_이메일은_중복이다() throws Exception {
        signUp("fan@example.com", PASSWORD, "김팬").andExpect(status().isCreated());

        signUp("FAN@example.com", PASSWORD, "이팬")
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("EMAIL_DUPLICATED"));
    }

    @Test
    void 같은_이메일로_동시에_가입하면_한_건만_성공한다() throws Exception {
        int requests = 10;
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();

        try (var executor = Executors.newFixedThreadPool(requests)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return signUp("fan@example.com", PASSWORD, "김팬").andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
        }

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(9);
        assertThat(jdbc.queryForObject("select count(*) from member", Integer.class)).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({
            "fan@example.com, 1234567, 김팬, password",
            "fan@example.com, 12345678901234567890123456789012345678901234567890123456789012345, 김팬, password",
            "fan@example.com, 비밀번호12345678, 김팬, password",
            "fan@example.com, pass word1, 김팬, password",
            "fan@example.com, , 김팬, password",
            "fan@example.com, password1!, ' ', name",
            "not-an-email, password1!, 김팬, email",
            ", password1!, 김팬, email"
    })
    void 잘못된_입력은_항목별로_알려준다(String email, String password, String name, String field) throws Exception {
        signUp(email, password, name)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].message").isNotEmpty());
    }

    @Test
    void 길이_제한을_넘는_이메일과_이름은_거절한다() throws Exception {
        String domain = ("a".repeat(60) + ".").repeat(4) + "com";

        signUp("fan-fan-fan@" + domain, PASSWORD, "김".repeat(51))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(
                        containsInAnyOrder("email", "name")));
    }

    @ParameterizedTest
    @ValueSource(ints = {8, 64})
    void 비밀번호는_8자부터_64자까지_쓸_수_있다(int length) throws Exception {
        signUp("fan@example.com", "a".repeat(length), "김팬").andExpect(status().isCreated());
    }

    @Test
    void 읽을_수_없는_본문은_잘못된_입력이다() throws Exception {
        mvc.perform(post("/api/members").with(csrfCookie()).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 응답에_비밀번호가_없다() throws Exception {
        String body = signUp("fan@example.com", PASSWORD, "김팬")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("password");
    }

    @Test
    void 입력_오류를_영어로_알린다() throws Exception {
        signUp("fan@example.com", PASSWORD, " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Please check your details."))
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("Please enter your name."));
    }

    private ResultActions signUp(String email, String password, String name) throws Exception {
        return mvc.perform(post("/api/members")
                .with(csrfCookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": %s, "password": %s, "name": %s}
                        """.formatted(json(email), json(password), json(name))));
    }

    private static String json(String value) {
        return value == null ? "null" : '"' + value + '"';
    }
}
