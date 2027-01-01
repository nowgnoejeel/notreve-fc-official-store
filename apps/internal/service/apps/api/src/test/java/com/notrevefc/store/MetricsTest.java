package com.notrevefc.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.notrevefc.store.TestLogin.Session;
import com.notrevefc.store.member.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

/** 지표는 로그인 없이 볼 수 있으므로 고객용 포트에 나오지 않아야 한다. */
@IntegrationTest
@AutoConfigureMetrics
class MetricsTest {

    @LocalServerPort
    int port;

    @LocalManagementPort
    int managementPort;

    @Autowired
    TestLogin login;

    @Test
    void 관리_포트에서_지표를_보여준다() {
        // 다른 테스트가 남긴 상품의 영향을 받지 않도록 없는 상품을 조회한다.
        assertThat(get(port, "/api/products/0", "").getStatusCode().value()).isEqualTo(404);

        ResponseEntity<String> metrics = get(managementPort, "/actuator/prometheus", "");

        assertThat(metrics.getStatusCode().value()).isEqualTo(200);
        assertThat(metrics.getBody()).containsPattern(
                "http_server_requests_seconds_bucket\\{[^}]*uri=\"/api/products/\\{id}\"");
    }

    @Test
    void 고객용_포트에서는_지표를_볼_수_없다() throws Exception {
        Session admin = login.loginOnly(Role.ADMIN);

        for (String path : new String[] {"/actuator/prometheus", "/actuator/health"}) {
            for (String cookie : new String[] {"", "SESSION=" + admin.cookie().getValue()}) {
                assertThat(get(port, path, cookie).getStatusCode().value()).as(path).isEqualTo(404);
            }
        }
    }

    @Test
    void 관리_포트에는_상태와_지표만_있다() {
        for (String path : new String[] {"/actuator/env", "/actuator/heapdump", "/api/products"}) {
            assertThat(get(managementPort, path, "").getStatusCode().is2xxSuccessful()).as(path).isFalse();
        }
    }

    private static ResponseEntity<String> get(int port, String path, String cookie) {
        return RestClient.create("http://localhost:" + port).get().uri(path)
                .headers(headers -> {
                    if (!cookie.isEmpty()) {
                        headers.add(HttpHeaders.COOKIE, cookie);
                    }
                })
                .retrieve()
                .onStatus(status -> true, (request, response) -> {
                })
                .toEntity(String.class);
    }
}
