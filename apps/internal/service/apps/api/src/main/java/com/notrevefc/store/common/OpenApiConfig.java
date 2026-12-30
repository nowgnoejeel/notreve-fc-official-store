package com.notrevefc.store.common;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfig {

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("Notreve FC 공식 스토어 API")
                .version("v1")
                // 로그아웃은 Spring Security 필터가 처리해 목록에 자동으로 나오지 않는다.
                .description("""
                        로그인하면 세션 쿠키가 저장되어 다른 API도 호출할 수 있습니다.

                        로그아웃은 `POST /api/auth/logout`이며 성공하면 204로 응답합니다.
                        """));
    }
}
