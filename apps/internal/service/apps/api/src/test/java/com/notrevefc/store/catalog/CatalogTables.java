package com.notrevefc.store.catalog;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

final class CatalogTables {

    private CatalogTables() {
    }

    /** 외래 키 순서에 맞춰 상품과 재고를 모두 비운다. */
    static void clear(JdbcTemplate jdbc) {
        for (String table : List.of("stock_change", "stock", "product_badge", "badge", "player", "product_variant",
                "product_category", "product")) {
            jdbc.update("delete from " + table);
        }
    }
}
