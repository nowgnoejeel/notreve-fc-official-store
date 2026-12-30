package com.notrevefc.store;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTest {

    @Test
    void 모듈_경계를_지킨다() {
        ApplicationModules.of(StoreApplication.class).verify();
    }
}
