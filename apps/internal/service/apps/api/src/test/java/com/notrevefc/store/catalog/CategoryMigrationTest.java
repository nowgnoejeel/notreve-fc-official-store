package com.notrevefc.store.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.stream.Collectors;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.mysql.MySQLContainer;

/** 분류를 여러 개 가진 기존 상품을 카테고리 하나로 옮기는 마이그레이션을 확인한다. */
class CategoryMigrationTest {

    private static final MySQLContainer MYSQL = new MySQLContainer("mysql:9.7")
            .withTmpFs(Map.of("/var/lib/mysql", "rw"));

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void 이전_구조에_상품을_넣고_마이그레이션을_마친다() {
        MYSQL.start();
        jdbc = new JdbcTemplate(
                new DriverManagerDataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword()));
        flyway("20").migrate();
        jdbc.update("insert into badge (id, name, price) values (1, 'Reimerp League Player', 700)");
        product("markable", 1500, null, "M", "KIT", "MEN");
        long badgeOnly = product("badge only", null, null, "M", "KIT", "WOMEN");
        jdbc.update("insert into product_badge (product_id, badge_id) values (?, 1)", badgeOnly);
        product("socks", null, null, "ONE_SIZE", "KIT", "KIDS");
        product("shorts", null, null, "M", "KIT", "MEN", "WOMEN");
        product("kit and training", 1500, null, "M", "TRAINING", "KIT");
        product("training", null, 1500, "M", "TRAINING", "MEN", "CLEARANCE");
        product("retro", null, null, "M", "RETRO", "MEN");
        product("accessory", null, null, "ONE_SIZE", "ACCESSORY");
        product("women only", null, 1500, "M", "WOMEN");
        product("clearance without sale price", null, null, "M", "CLEARANCE");

        flyway("latest").migrate();
    }

    @AfterAll
    static void 컨테이너를_멈춘다() {
        MYSQL.stop();
    }

    @Test
    void 기존_상품을_새_카테고리로_옮긴다() {
        assertThat(values("concat(c.category_group, ' > ', c.name)")).containsExactlyInAnyOrderEntriesOf(Map.of(
                "markable", "KITS > Shirts",
                "badge only", "KITS > Shirts",
                "socks", "KITS > Socks",
                "shorts", "KITS > Shorts",
                "kit and training", "KITS > Shirts",
                "training", "TRAINING > Tops",
                "retro", "RETRO > Shirts",
                "accessory", "ACCESSORIES > Souvenirs",
                "women only", "CLOTHING > T-Shirts",
                "clearance without sale price", "CLOTHING > T-Shirts"));
    }

    @Test
    void 대상은_하나일_때만_옮긴다() {
        assertThat(values("coalesce(p.audience, 'none')")).containsExactlyInAnyOrderEntriesOf(Map.of(
                "markable", "MEN",
                "badge only", "WOMEN",
                "socks", "KIDS",
                "shorts", "none",
                "kit and training", "none",
                "training", "MEN",
                "retro", "MEN",
                "accessory", "none",
                "women only", "WOMEN",
                "clearance without sale price", "none"));
    }

    @Test
    void 클리어런스는_할인가가_있을_때만_켠다() {
        assertThat(jdbc.queryForList("select name from product where clearance", String.class))
                .containsExactly("training");
    }

    private static Flyway flyway(String target) {
        return Flyway.configure().dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())
                .target(target).load();
    }

    private static long product(String name, Integer markingPrice, Integer salePrice, String size,
            String... categories) {
        jdbc.update("""
                insert into product (name, description, price, sale_price, status, marking_price, created_at)
                values (?, '', 8000, ?, 'DRAFT', ?, now(6))
                """, name, salePrice, markingPrice);
        long id = jdbc.queryForObject("select id from product where name = ?", Long.class, name);
        jdbc.update("insert into product_variant (product_id, size) values (?, ?)", id, size);
        for (String category : categories) {
            jdbc.update("insert into product_category (product_id, category) values (?, ?)", id, category);
        }
        return id;
    }

    /** @return 상품 이름별 값 */
    private static Map<String, String> values(String expression) {
        return jdbc.query("select p.name, " + expression + " from product p join category c on c.id = p.category_id",
                        (row, number) -> Map.entry(row.getString(1), row.getString(2))).stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
