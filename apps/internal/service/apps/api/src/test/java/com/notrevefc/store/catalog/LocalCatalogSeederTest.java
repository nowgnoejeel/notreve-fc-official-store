package com.notrevefc.store.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.catalog.application.ProductQueryService;
import com.notrevefc.store.catalog.application.ProductQueryService.ListedProduct;
import com.notrevefc.store.catalog.application.ProductQueryService.ProductCondition;
import com.notrevefc.store.catalog.application.ProductQueryService.SizeOption;
import com.notrevefc.store.catalog.domain.Category;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.ProductSort;
import com.notrevefc.store.catalog.image.ImageProperties;
import com.notrevefc.store.catalog.seed.LocalCatalogSeeder;
import com.notrevefc.store.common.PageQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

class LocalCatalogSeederTest {

    @Nested
    @IntegrationTest
    @ActiveProfiles("local")
    class 로컬_프로필 {

        @Autowired
        LocalCatalogSeeder seeder;

        @Autowired
        ProductQueryService productQueryService;

        @Autowired
        ImageProperties imageProperties;

        @Autowired
        JdbcTemplate jdbc;

        @BeforeEach
        void 상품을_비우고_예시_상품을_만든다() {
            StoreTables.clear(jdbc);
            seeder.run(new DefaultApplicationArguments());
        }

        @Test
        void 로컬에서는_예시_상품을_한_번만_만든다() {
            seeder.run(new DefaultApplicationArguments());

            assertThat(jdbc.queryForList("select status, count(*) as count from product group by status"))
                    .containsExactlyInAnyOrder(
                            Map.of("status", "ON_SALE", "count", 10L),
                            Map.of("status", "DRAFT", "count", 1L),
                            Map.of("status", "STOPPED", "count", 1L));
            assertThat(count("select count(*) from player")).isEqualTo(11);
            assertThat(jdbc.queryForList("select name, price from badge order by id"))
                    .containsExactly(
                            Map.of("name", "Premier League Player", "price", 700),
                            Map.of("name", "PL Player And No Room For Racism", "price", 1200));
        }

        @Test
        void 예시_상품은_모든_분류와_유니폼_종류를_포함한다() {
            assertThat(jdbc.queryForList("select distinct category from product_category", String.class))
                    .containsExactlyInAnyOrderElementsOf(Arrays.stream(Category.values()).map(Enum::name).toList());
            assertThat(jdbc.queryForList("select distinct kit_type from product where kit_type is not null",
                    String.class))
                    .containsExactlyInAnyOrderElementsOf(Arrays.stream(KitType.values()).map(Enum::name).toList());
        }

        @Test
        void 전체_품절과_일부_품절과_할인_상품이_있다() {
            List<ListedProduct> products = productQueryService.list(
                    new ProductCondition(null, null, null, null, ProductSort.LATEST), new PageQuery(null, null))
                    .getContent();

            assertThat(products.stream().filter(ListedProduct::soldOut)).hasSize(1);
            assertThat(products.stream().filter(product -> !product.soldOut())
                    .filter(product -> productQueryService.get(product.id()).sizes().stream()
                            .anyMatch(SizeOption::soldOut))).hasSize(1);
            assertThat(count("""
                    select count(*) from product p join product_category c on c.product_id = p.id
                    where c.category = 'CLEARANCE' and p.sale_price is null
                    """)).isZero();
        }

        @Test
        void 모든_유니폼에_배지_두_종류를_연결한다() {
            assertThat(jdbc.queryForList("""
                    select (select count(*) from product_badge b where b.product_id = p.id)
                    from product p where p.kit_type is not null
                    """, Integer.class)).isNotEmpty().containsOnly(2);
        }

        @Test
        void 예시_상품의_이미지_파일이_있다() throws IOException {
            List<String> fileNames = jdbc.queryForList("select file_name from product_image", String.class);

            assertThat(fileNames).hasSizeGreaterThanOrEqualTo(11);
            for (String fileName : fileNames) {
                assertThat(Files.size(imageProperties.directory().resolve(fileName))).isPositive();
            }
        }

        @Test
        void 예시_상품은_영어로_쓴다() {
            assertThat(jdbc.queryForList("select concat(name, ' ', description) from product", String.class))
                    .isNotEmpty().allSatisfy(text -> assertThat(text).doesNotContainPattern("[가-힣]"));
        }

        @Test
        void 예시_재고도_이력을_남긴다() {
            assertThat(count("select count(*) from stock where on_hand > 0")).isPositive()
                    .isEqualTo(count("select count(*) from stock_change where type = 'RECEIPT'"));
        }

        private int count(String sql) {
            return jdbc.queryForObject(sql, Integer.class);
        }
    }

    @Nested
    @IntegrationTest
    class 기본_프로필 {

        @Autowired
        ApplicationContext context;

        @Test
        void 기본_프로필에는_예시_상품_생성기가_없다() {
            assertThat(context.getBeanNamesForType(LocalCatalogSeeder.class)).isEmpty();
        }
    }
}
