package com.notrevefc.store;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.web.client.RestClient;

@IntegrationTest
class StoreApplicationTest {

    @LocalManagementPort
    int managementPort;

    @Test
    void 상태_확인_API가_UP을_반환한다() {
        RestClient management = RestClient.create("http://localhost:" + managementPort);

        assertThat(management.get().uri("/actuator/health").retrieve().body(String.class))
                .contains("\"status\":\"UP\"");
        assertThat(management.get().uri("/actuator/health/readiness").retrieve().body(String.class))
                .contains("\"status\":\"UP\"");
    }
}
