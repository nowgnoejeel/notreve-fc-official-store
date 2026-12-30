package com.notrevefc.store.member;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@IntegrationTest
@Import(AuthorizationTest.AdminPingController.class)
class AuthorizationTest {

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
    void 회원을_비운다() {
        jdbc.update("delete from member");
    }

    @Test
    void 로그인하지_않으면_401이다() throws Exception {
        mvc.perform(get("/api/members/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("LOGIN_REQUIRED"))
                // 로그인하지 않은 요청마다 세션이 DB에 쌓이면 안 된다.
                .andExpect(cookie().doesNotExist("SESSION"));
    }

    @Test
    void 고객은_관리자_API에_접근할_수_없다() throws Exception {
        mvc.perform(get("/api/admin/ping").cookie(login("fan@example.com", Role.CUSTOMER)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mvc.perform(get("/api/admin/ping").cookie(login("admin@example.com", Role.ADMIN)))
                .andExpect(status().isOk());
    }

    private Cookie login(String email, Role role) throws Exception {
        members.save(new Member(email, passwordEncoder.encode(PASSWORD), "김팬", role));
        Cookie session = mvc.perform(post("/api/auth/login").with(csrfCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");
        assertThat(session).isNotNull();
        return session;
    }

    @RestController
    static class AdminPingController {

        @GetMapping("/api/admin/ping")
        String ping() {
            return "pong";
        }
    }
}
