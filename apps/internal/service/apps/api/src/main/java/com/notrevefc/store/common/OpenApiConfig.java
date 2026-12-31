package com.notrevefc.store.common;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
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

    /** 응답은 값이 없는 필드도 {@code null}로 항상 보내므로 모든 필드를 필수로 적는다. */
    @Bean
    OpenApiCustomizer requiredResponseFields() {
        return openApi -> {
            Map<String, Schema> schemas = openApi.getComponents().getSchemas();
            Set<String> visited = new HashSet<>();
            schemas.keySet().stream().filter(name -> name.endsWith("Response"))
                    .forEach(name -> requireAllFields(name, schemas, visited));
        };
    }

    private static void requireAllFields(String name, Map<String, Schema> schemas, Set<String> visited) {
        Schema<?> schema = schemas.get(name);
        if (!visited.add(name) || schema.getProperties() == null) {
            return;
        }
        schema.setRequired(new ArrayList<>(schema.getProperties().keySet()));
        for (Schema<?> property : schema.getProperties().values()) {
            referencedNames(property).forEach(next -> requireAllFields(next, schemas, visited));
        }
    }

    /** 필드가 직접, 목록으로, 또는 {@code null}과 함께 참조하는 타입의 이름. */
    private static List<String> referencedNames(Schema<?> property) {
        List<String> names = new ArrayList<>();
        if (property.get$ref() != null) {
            names.add(property.get$ref().substring(property.get$ref().lastIndexOf('/') + 1));
        }
        if (property.getItems() != null) {
            names.addAll(referencedNames(property.getItems()));
        }
        if (property.getOneOf() != null) {
            property.getOneOf().forEach(option -> names.addAll(referencedNames(option)));
        }
        return names;
    }
}
