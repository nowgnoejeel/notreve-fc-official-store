package com.notrevefc.store.member;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class LoginTest {

    private static final String EMAIL = "fan@example.com";
    private static final String PASSWORD = "password1!";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MemberRepository members;

    @Autowired
    PasswordEncoder passwordEncoder;

    @BeforeEach
    void 회원을_한_명만_둔다() {
        jdbc.update("delete from member");
        saveMember(EMAIL);
    }

    @Test
    void 로그인하면_내_정보를_볼_수_있다() throws Exception {
        Cookie session = login(EMAIL, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.name").value("김팬"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(cookie().httpOnly("SESSION", true))
                .andExpect(cookie().sameSite("SESSION", "Lax"))
                .andReturn().getResponse().getCookie("SESSION");

        mvc.perform(get("/api/members/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.name").value("김팬"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void 가입할_때와_대소문자가_달라도_로그인된다() throws Exception {
        login(" FAN@Example.com ", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void 없는_이메일과_틀린_비밀번호의_응답이_같다() throws Exception {
        String unknownEmail = loginFailure("nobody@example.com", PASSWORD);
        String wrongPassword = loginFailure(EMAIL, "wrong-password");

        assertThat(unknownEmail).isEqualTo(wrongPassword);
    }

    @Test
    void 비밀번호_길이_제한을_넘겨도_로그인_실패로_응답한다() throws Exception {
        loginFailure(EMAIL, "a".repeat(100));
        loginFailure("nobody@example.com", "a".repeat(100));
    }

    @ParameterizedTest
    @CsvSource({", password1!, email", "fan@example.com, , password"})
    void 빠진_입력은_항목별로_알려준다(String email, String password, String field) throws Exception {
        login(email, password)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field));
    }

    @Test
    void 로그인하면_세션_ID가_바뀐다() throws Exception {
        Cookie before = loginSession(EMAIL);

        Cookie after = mvc.perform(post("/api/auth/login").with(csrfCookie()).cookie(before)
                        .contentType(MediaType.APPLICATION_JSON).content(body(EMAIL, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");

        assertThat(after).isNotNull();
        assertThat(after.getValue()).isNotEqualTo(before.getValue());
        mvc.perform(get("/api/members/me").cookie(before)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/members/me").cookie(after)).andExpect(status().isOk());
    }

    @Test
    void 이메일이_100자를_넘어도_로그인된다() throws Exception {
        String email = "fan@" + "a".repeat(60) + "." + "b".repeat(60) + ".com";
        saveMember(email);

        login(email, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void 세션은_회원_ID로_저장하고_비밀번호_해시를_담지_않는다() throws Exception {
        jdbc.update("delete from SPRING_SESSION");
        loginSession(EMAIL);

        long id = jdbc.queryForObject("select id from member", Long.class);
        assertThat(jdbc.queryForObject("select PRINCIPAL_NAME from SPRING_SESSION", String.class))
                .isEqualTo(String.valueOf(id));
        assertThat(jdbc.queryForObject("select MAX_INACTIVE_INTERVAL from SPRING_SESSION", Integer.class))
                .isEqualTo(2 * 60 * 60);
        List<byte[]> attributes = jdbc.queryForList(
                "select ATTRIBUTE_BYTES from SPRING_SESSION_ATTRIBUTES", byte[].class);
        assertThat(attributes).isNotEmpty().allSatisfy(bytes ->
                assertThat(new String(bytes, StandardCharsets.ISO_8859_1)).doesNotContain("bcrypt", PASSWORD));
    }

    @Test
    void 로그아웃하면_기존_쿠키를_쓸_수_없다() throws Exception {
        Cookie session = loginSession(EMAIL);

        mvc.perform(post("/api/auth/logout").with(csrfCookie()).cookie(session)).andExpect(status().isNoContent());

        mvc.perform(get("/api/members/me").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void CSRF_토큰이_없으면_거절한다() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body(EMAIL, PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        Cookie token = mvc.perform(get("/actuator/health")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(token).isNotNull();
        mvc.perform(post("/api/auth/login").cookie(token).header("X-XSRF-TOKEN", token.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(body(EMAIL, PASSWORD)))
                .andExpect(status().isOk());
    }

    private String loginFailure(String email, String password) throws Exception {
        return login(email, password)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("LOGIN_FAILED"))
                .andExpect(cookie().doesNotExist("SESSION"))
                .andReturn().getResponse().getContentAsString();
    }

    private Cookie loginSession(String email) throws Exception {
        Cookie session = login(email, PASSWORD)
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");
        assertThat(session).isNotNull();
        return session;
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrfCookie())
                .contentType(MediaType.APPLICATION_JSON).content(body(email, password)));
    }

    private void saveMember(String email) {
        members.save(new Member(email, passwordEncoder.encode(PASSWORD), "김팬", Role.CUSTOMER));
    }

    private static String body(String email, String password) {
        return """
                {"email": %s, "password": %s}
                """.formatted(json(email), json(password));
    }

    private static String json(String value) {
        return value == null ? "null" : '"' + value + '"';
    }
}
