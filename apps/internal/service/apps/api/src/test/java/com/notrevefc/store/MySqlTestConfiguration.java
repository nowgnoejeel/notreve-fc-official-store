package com.notrevefc.store;

import java.util.Map;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;

@TestConfiguration(proxyBeanMethods = false)
class MySqlTestConfiguration {

    @Bean
    @ServiceConnection
    MySQLContainer mySqlContainer() {
        return new MySQLContainer("mysql:9.7")
                // 테스트 데이터는 남길 필요가 없으므로 메모리에 두어 컨테이너를 빨리 시작한다.
                .withTmpFs(Map.of("/var/lib/mysql", "rw"));
    }
}
