package com.notrevefc.store;

import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.util.ObjectUtils;

/**
 * 브라우저처럼 CSRF 토큰을 쿠키와 헤더로 보낸다.
 * Spring Security의 {@code csrf()}는 함께 쓰는 필터의 토큰 저장소를 세션 방식으로 바꿔서, 다른 테스트까지 실제 설정과 달라진다.
 */
public final class CsrfCookie {

    private static final String TOKEN = "test-csrf-token";

    private CsrfCookie() {
    }

    public static RequestPostProcessor csrfCookie() {
        return request -> {
            Cookie cookie = new Cookie("XSRF-TOKEN", TOKEN);
            Cookie[] cookies = request.getCookies();
            request.setCookies(cookies == null ? new Cookie[] {cookie} : ObjectUtils.addObjectToArray(cookies, cookie));
            request.addHeader("X-XSRF-TOKEN", TOKEN);
            return request;
        };
    }
}
