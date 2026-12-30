package com.notrevefc.store;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/** 회원 기능이 아닌 테스트에서 권한만 필요할 때 쓰는 로그인. */
@TestComponent
public class TestLogin {

    private static final String PASSWORD = "password1!";

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final MemberRepository members;
    private final PasswordEncoder passwordEncoder;

    TestLogin(MockMvc mvc, JdbcTemplate jdbc, MemberRepository members, PasswordEncoder passwordEncoder) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.members = members;
        this.passwordEncoder = passwordEncoder;
    }

    /** 다른 회원을 모두 지우고 새 회원으로 로그인한다. */
    public Session loginOnly(Role role) throws Exception {
        jdbc.update("delete from member");
        String email = "test@example.com";
        long memberId = members.save(new Member(email, passwordEncoder.encode(PASSWORD), "김팬", role)).getId();
        Cookie cookie = mvc.perform(post("/api/auth/login").with(csrfCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");
        assertThat(cookie).isNotNull();
        return new Session(memberId, cookie);
    }

    public record Session(long memberId, Cookie cookie) {
    }
}
