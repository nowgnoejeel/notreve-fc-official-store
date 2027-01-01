package com.notrevefc.store.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.catalog.application.ProductQueryService;
import com.notrevefc.store.catalog.application.ProductQueryService.ListedProduct;
import com.notrevefc.store.catalog.application.ProductQueryService.ProductCondition;
import com.notrevefc.store.catalog.application.ProductQueryService.SizeOption;
import com.notrevefc.store.catalog.domain.Audience;
import com.notrevefc.store.catalog.domain.CategoryGroup;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.ProductSort;
import com.notrevefc.store.catalog.image.ImageProperties;
import com.notrevefc.store.catalog.seed.LocalCatalogSeeder;
import com.notrevefc.store.common.PageQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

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
                            Map.of("status", "ON_SALE", "count", 28L),
                            Map.of("status", "DRAFT", "count", 1L),
                            Map.of("status", "STOPPED", "count", 1L));
            assertThat(count("select count(*) from player")).isEqualTo(11);
            assertThat(jdbc.queryForList("select name, price from badge order by id"))
                    .containsExactly(
                            Map.of("name", "Reimerp League Player", "price", 700),
                            Map.of("name", "RL Player And No Room For Racism", "price", 1200));
        }

        @Test
        void 예시_상품은_모든_묶음과_대상과_유니폼_종류를_포함한다() {
            assertThat(jdbc.queryForList("""
                    select distinct c.category_group from product p join category c on c.id = p.category_id
                    """, String.class))
                    .containsExactlyInAnyOrderElementsOf(
                            Arrays.stream(CategoryGroup.values()).map(Enum::name).toList());
            assertThat(jdbc.queryForList("select distinct audience from product where audience is not null",
                    String.class))
                    .containsExactlyInAnyOrderElementsOf(Arrays.stream(Audience.values()).map(Enum::name).toList());
            assertThat(jdbc.queryForList("select distinct kit_type from product where kit_type is not null",
                    String.class))
                    .containsExactlyInAnyOrderElementsOf(Arrays.stream(KitType.values()).map(Enum::name).toList());
        }

        @Test
        void 필터에_따라_목록이_달라지도록_여러_카테고리의_상품이_있다() {
            assertThat(jdbc.queryForList("""
                    select concat_ws(' | ', p.name, p.price, c.category_group, c.name, coalesce(p.audience, '-'),
                        (select count(*) from product_variant v where v.product_id = p.id))
                    from product p join category c on c.id = p.category_id
                    where p.status = 'ON_SALE' and p.kit_type is null and p.name in ('Training Jacket',
                        'Training Shorts - Kids', '1986 Retro Track Jacket', 'Crest T-Shirt - Womens', 'Crest Hoodie',
                        'Crest Hoodie - Kids', 'Crest Beanie', 'Crest Backpack', 'Crest Football', 'Crest Keyring')
                    order by p.id desc
                    """, String.class)).containsExactly(
                    "Training Jacket | 6000 | TRAINING | Jackets | MEN | 5",
                    "Training Shorts - Kids | 2200 | TRAINING | Trousers & Shorts | KIDS | 4",
                    "1986 Retro Track Jacket | 5500 | RETRO | Clothing | MEN | 5",
                    "Crest T-Shirt - Womens | 2500 | CLOTHING | T-Shirts | WOMEN | 5",
                    "Crest Hoodie | 5000 | CLOTHING | Hoodies & Sweatshirts | MEN | 5",
                    "Crest Hoodie - Kids | 3800 | CLOTHING | Hoodies & Sweatshirts | KIDS | 4",
                    "Crest Beanie | 1500 | ACCESSORIES | Headwear | - | 1",
                    "Crest Backpack | 3000 | ACCESSORIES | Bags & Wallets | - | 1",
                    "Crest Football | 1800 | ACCESSORIES | Footballs & Equipment | - | 1",
                    "Crest Keyring | 500 | ACCESSORIES | Souvenirs | - | 1");
        }

        @Test
        void 전체_품절과_일부_품절과_할인_상품이_있다() {
            List<ListedProduct> products = productQueryService.list(
                    new ProductCondition(null, null, null, false, null, null, null), ProductSort.LATEST,
                    new PageQuery(0, 60))
                    .getContent();

            assertThat(products.stream().filter(ListedProduct::soldOut)).extracting(ListedProduct::name)
                    .containsExactlyInAnyOrder("2026-27 Away Shorts", "1986 Retro Home Shirt");
            assertThat(products.stream().filter(product -> !product.soldOut())
                    .filter(product -> productQueryService.get(product.id()).sizes().stream()
                            .anyMatch(SizeOption::soldOut))).hasSize(1);
            assertThat(jdbc.queryForList("select name from product where clearance", String.class))
                    .containsExactly("2025-26 Training T-Shirt");
        }

        @Test
        void 유니폼에만_마킹과_배지_두_종류를_연결한다() {
            List<Map<String, Object>> customisable = jdbc.queryForList("""
                    select p.name, (select count(*) from product_badge b where b.product_id = p.id) as badges
                    from product p where p.marking_price is not null
                    """);

            assertThat(customisable).hasSize(6).allSatisfy(product -> assertThat(product)
                    .hasEntrySatisfying("name", name -> assertThat((String) name).contains("Shirt"))
                    .containsEntry("badges", 2L));
            assertThat(count("select count(distinct product_id) from product_badge")).isEqualTo(6);
        }

        @Test
        void 홈_유니폼이_최신순의_처음에_나온다() {
            assertThat(productQueryService.list(
                    new ProductCondition(null, null, null, false, null, null, null), ProductSort.LATEST,
                    new PageQuery(null, null))
                    .getContent()).extracting(ListedProduct::name)
                    .startsWith("2026-27 Home Replica Shirt", "2026-27 Away Replica Shirt",
                            "2026-27 Third Replica Shirt", "2026-27 Goalkeeper Shirt", "2026-27 Home Shorts");
        }

        /** 관리자가 상품만 지우거나 선수를 먼저 등록한 DB에서도 스토어가 켜져야 한다. */
        @Test
        void 같은_선수와_배지가_이미_있으면_그대로_쓴다() {
            StoreTables.clear(jdbc);
            jdbc.update("insert into player (name, number) values ('HARPER', 1)");
            jdbc.update("insert into badge (name, price) values ('Reimerp League Player', 900)");

            seeder.run(new DefaultApplicationArguments());

            assertThat(count("select count(*) from product")).isEqualTo(30);
            assertThat(count("select count(*) from player")).isEqualTo(11);
            assertThat(jdbc.queryForObject("select name from player where number = 1", String.class))
                    .isEqualTo("HARPER");
            assertThat(jdbc.queryForList("select price from badge order by price", Integer.class))
                    .containsExactly(900, 1200);
        }

        /** 관리자가 카테고리의 이름을 바꾸고 상품을 모두 지운 DB에서도 스토어가 켜져야 한다. */
        @Test
        void 쓰던_카테고리가_없으면_다시_만든다() {
            StoreTables.clear(jdbc);
            jdbc.update("update category set name = 'Kit Shirts' where id = 1");
            try {
                seeder.run(new DefaultApplicationArguments());

                assertThat(jdbc.queryForObject("""
                        select count(*) from product p join category c on c.id = p.category_id
                        where c.category_group = 'KITS' and c.name = 'Shirts' and c.product_type = 'KIT_SHIRT'
                        """, Integer.class)).isEqualTo(6);
            } finally {
                StoreTables.clear(jdbc);
                jdbc.update("update category set name = 'Shirts' where id = 1");
            }
        }

        @Test
        void 예시_상품의_이미지_파일이_있다() throws IOException {
            List<String> fileNames = jdbc.queryForList("select file_name from product_image", String.class);

            assertThat(fileNames).hasSize(30);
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
    @ActiveProfiles("local")
    class 사진_폴더가_있는_로컬_프로필 {

        @TempDir
        static Path photos;

        @Autowired
        LocalCatalogSeeder seeder;

        @Autowired
        ImageProperties imageProperties;

        @Autowired
        JdbcTemplate jdbc;

        @DynamicPropertySource
        static void 사진_폴더를_지정한다(DynamicPropertyRegistry registry) {
            registry.add("store.sample-images.directory", photos::toString);
        }

        @Test
        void 있는_사진을_정한_순서로_등록하고_없는_상품은_그린다() throws IOException {
            Path directory = Files.createDirectories(photos.resolve("home-shirt"));
            byte[] thumbnail = png(1);
            byte[] back = png(2);
            Files.write(directory.resolve("home-shirt-back.png"), back);
            Files.write(directory.resolve("home-shirt-back-for-number.png"), png(3));
            Files.write(directory.resolve("home-shirt-thumbnail.png"), thumbnail);
            StoreTables.clear(jdbc);

            seeder.run(new DefaultApplicationArguments());

            List<String> fileNames = jdbc.queryForList("""
                    select i.file_name from product_image i join product p on p.id = i.product_id
                    where p.name = '2026-27 Home Replica Shirt' order by i.sort_order
                    """, String.class);
            assertThat(fileNames).hasSize(2);
            assertThat(imageProperties.directory().resolve(fileNames.get(0))).hasBinaryContent(thumbnail);
            assertThat(imageProperties.directory().resolve(fileNames.get(1))).hasBinaryContent(back);
            assertThat(jdbc.queryForObject("select count(*) from product", Integer.class)).isEqualTo(30);
            assertThat(jdbc.queryForObject("select count(*) from product_image", Integer.class)).isEqualTo(31);
        }

        private static byte[] png(int size) throws IOException {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB), "png", output);
            return output.toByteArray();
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
