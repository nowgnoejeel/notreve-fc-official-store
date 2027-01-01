package com.notrevefc.store.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.catalog.application.CategoryService;
import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.domain.Audience;
import com.notrevefc.store.catalog.domain.CategoryGroup;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.ProductType;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.inventory.Inventory;
import jakarta.persistence.EntityManagerFactory;
import org.hamcrest.Matcher;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

/** 모든 조회는 로그인하지 않고 요청한다. */
@IntegrationTest
class ProductFilterTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestCatalog testCatalog;

    @Autowired
    ProductAdminService productAdminService;

    @Autowired
    CategoryService categoryService;

    @Autowired
    Inventory inventory;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void 상품을_비운다() {
        StoreTables.clear(jdbc);
    }

    @Test
    void 판매_중인_상품에_있는_값만_준다() throws Exception {
        testCatalog.onSale(kit("품절", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME), Size.S);
        long inStock = testCatalog.onSale(general("모자", TestCatalog.HEADWEAR, null), Size.ONE_SIZE);
        inventory.receive(testCatalog.variantId(inStock, Size.ONE_SIZE), 1, "입고", null);
        productAdminService.create(kit("준비 중", TestCatalog.KIT_SHORTS, Audience.WOMEN, KitType.AWAY),
                Set.of(Size.M));
        long stopped = testCatalog.onSale(kit("중지", TestCatalog.KIT_SOCKS, Audience.KIDS, KitType.THIRD), Size.L);
        productAdminService.changeStatus(stopped, ProductStatus.STOPPED);

        filters("").andExpect(status().isOk())
                .andExpect(categories("Shirts", "Headwear"))
                .andExpect(jsonPath("$.categories[0].id").value(1))
                .andExpect(jsonPath("$.categories[0].group").value("KITS"))
                .andExpect(audiences("MEN"))
                .andExpect(kitTypes("HOME"))
                .andExpect(sizes("S", "ONE_SIZE"));
        filters("?audience=MEN").andExpect(categories("Shirts", "Headwear"));
        filters("?categoryId=16").andExpect(audiences())
                .andExpect(kitTypes())
                .andExpect(sizes("ONE_SIZE"));
    }

    @Test
    void 자신을_뺀_나머지_조건으로_찾는다() throws Exception {
        testCatalog.onSale(kit("셔츠", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME), Size.M);
        testCatalog.onSale(kit("셔츠", TestCatalog.KIT_SHIRTS, Audience.WOMEN, KitType.AWAY), Size.L);
        testCatalog.onSale(kit("반바지", TestCatalog.KIT_SHORTS, Audience.KIDS, KitType.THIRD), Size.AGE_7_8);
        testCatalog.onSale(kit("양말", TestCatalog.KIT_SOCKS, Audience.MEN, KitType.HOME), Size.ONE_SIZE);

        filters("?categoryId=1").andExpect(categories("Shirts", "Shorts", "Socks"))
                .andExpect(audiences("MEN", "WOMEN"))
                .andExpect(kitTypes("HOME", "AWAY"))
                .andExpect(sizes("M", "L"));
        filters("?audience=MEN")
                .andExpect(audiences("MEN", "WOMEN", "KIDS"))
                .andExpect(kitTypes("HOME"))
                .andExpect(sizes("M", "ONE_SIZE"));
        filters("?kitType=AWAY")
                .andExpect(audiences("WOMEN"))
                .andExpect(kitTypes("HOME", "AWAY", "THIRD"))
                .andExpect(sizes("L"));
        filters("?size=AGE_7_8")
                .andExpect(audiences("KIDS"))
                .andExpect(kitTypes("THIRD"))
                .andExpect(sizes("M", "L", "AGE_7_8", "ONE_SIZE"));
    }

    @Test
    void 묶음을_골라도_다른_묶음의_카테고리를_준다() throws Exception {
        testCatalog.onSale(kit("Home Shirt", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME), Size.M);
        testCatalog.onSale(kit("Away Socks", TestCatalog.KIT_SOCKS, Audience.KIDS, KitType.AWAY), Size.ONE_SIZE);
        testCatalog.onSale(general("Training Shirt", TestCatalog.TRAINING_TOPS, Audience.WOMEN), Size.L);

        filters("?group=KITS").andExpect(categories("Shirts", "Socks", "Tops"))
                .andExpect(audiences("MEN", "KIDS"))
                .andExpect(kitTypes("HOME", "AWAY"))
                .andExpect(sizes("M", "ONE_SIZE"));
    }

    @Test
    void 필터를_골라도_카테고리_목록은_바뀌지_않는다() throws Exception {
        testCatalog.onSale(kit("셔츠", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME), Size.M);
        testCatalog.onSale(general("트레이닝", TestCatalog.TRAINING_TOPS, Audience.WOMEN), Size.L);
        testCatalog.onSale(general("모자", TestCatalog.HEADWEAR, null), Size.ONE_SIZE);

        for (String filter : List.of("audience=WOMEN", "clearance=true", "kitType=HOME", "size=L",
                "audience=WOMEN&size=L&categoryId=16")) {
            filters("?" + filter).andExpect(categories("Shirts", "Tops", "Headwear"));
        }
    }

    @Test
    void 검색어는_항상_적용한다() throws Exception {
        testCatalog.onSale(kit("Home Shirt", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME), Size.M);
        testCatalog.onSale(kit("Away Socks", TestCatalog.KIT_SOCKS, Audience.KIDS, KitType.AWAY), Size.ONE_SIZE);
        testCatalog.onSale(general("Training Shirt", TestCatalog.TRAINING_TOPS, Audience.WOMEN), Size.L);

        filters("?q=shirt").andExpect(categories("Shirts", "Tops"))
                .andExpect(audiences("MEN", "WOMEN"))
                .andExpect(kitTypes("HOME"))
                .andExpect(sizes("M", "L"));
    }

    @Test
    void 클리어런스_상품이_있거나_이미_골랐을_때만_클리어런스를_준다() throws Exception {
        testCatalog.onSale(general("모자", TestCatalog.HEADWEAR, null), Size.ONE_SIZE);
        filters("").andExpect(clearance(false));
        filters("?clearance=true").andExpect(clearance(true));

        testCatalog.onSale(new ProductDetails("클리어런스", "설명", 5000, 1000, TestCatalog.TRAINING_TOPS,
                Audience.MEN, true, null, null, null), Size.M);

        filters("").andExpect(clearance(true));
        filters("?audience=MEN").andExpect(clearance(true));
        filters("?categoryId=16").andExpect(clearance(false));
        filters("?clearance=true").andExpect(audiences("MEN")).andExpect(sizes("M"));
    }

    @Test
    void 고른_값은_상품이_없어도_준다() throws Exception {
        testCatalog.onSale(general("트레이닝", TestCatalog.TRAINING_TOPS, Audience.MEN), Size.M);

        filters("?categoryId=3").andExpect(categories("Socks", "Tops"));
        filters("?audience=KIDS").andExpect(audiences("MEN", "KIDS"));
        filters("?kitType=THIRD").andExpect(kitTypes("THIRD"));
        filters("?size=S").andExpect(sizes("S", "M"));
    }

    @Test
    void 삭제된_카테고리는_골랐어도_주지_않는다() throws Exception {
        testCatalog.onSale(general("트레이닝", TestCatalog.TRAINING_TOPS, Audience.MEN), Size.M);
        long deleted = categoryService.add(CategoryGroup.KITS, "Gloves", ProductType.KIT_OTHER).getId();
        categoryService.delete(deleted);

        filters("?categoryId=" + deleted).andExpect(status().isOk())
                .andExpect(categories("Tops"))
                .andExpect(audiences())
                .andExpect(sizes());
    }

    @Test
    void 정해진_순서로_준다() throws Exception {
        testCatalog.onSale(general("모자", TestCatalog.HEADWEAR, Audience.KIDS), Size.ONE_SIZE);
        testCatalog.onSale(general("레트로", TestCatalog.RETRO_SHIRTS, Audience.WOMEN), Size.AGE_7_8);
        testCatalog.onSale(general("티셔츠", TestCatalog.CLOTHING_T_SHIRTS, Audience.MEN), Size.XXL, Size.XS);
        testCatalog.onSale(general("트레이닝", TestCatalog.TRAINING_TOPS, Audience.MEN), Size.XL, Size.M);
        testCatalog.onSale(kit("반바지", TestCatalog.KIT_SHORTS, Audience.KIDS, KitType.GOALKEEPER), Size.M);
        testCatalog.onSale(kit("셔츠", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.AWAY), Size.M, Size.S);
        testCatalog.onSale(kit("셔츠", TestCatalog.KIT_SHIRTS, Audience.WOMEN, KitType.HOME), Size.S);
        testCatalog.onSale(kit("양말", TestCatalog.KIT_SOCKS, Audience.MEN, KitType.THIRD), Size.ONE_SIZE);
        categoryService.changeOrder(CategoryGroup.KITS,
                List.of(TestCatalog.KIT_SOCKS, TestCatalog.KIT_SHIRTS, TestCatalog.KIT_SHORTS));

        filters("").andExpect(jsonPath("$.categories[*].id").value(contains(3, 1, 2, 4, 7, 14, 16)))
                .andExpect(audiences("MEN", "WOMEN", "KIDS"))
                .andExpect(kitTypes("HOME", "AWAY", "THIRD", "GOALKEEPER"))
                .andExpect(sizes("XS", "S", "M", "XL", "XXL", "AGE_7_8", "ONE_SIZE"));
    }

    @Test
    void 상품이_늘어도_쿼리_수가_같다() throws Exception {
        testCatalog.onSale(kit("셔츠", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME), Size.S);
        testCatalog.onSale(kit("양말", TestCatalog.KIT_SOCKS, Audience.MEN, KitType.AWAY), Size.M);
        long few = statementsForFilters();
        List<Long> categoryIds = List.of(TestCatalog.KIT_SHIRTS, TestCatalog.KIT_SHORTS, TestCatalog.KIT_SOCKS);
        for (int i = 0; i < 18; i++) {
            testCatalog.onSale(kit("상품 " + i, categoryIds.get(i % 3), Audience.values()[i % 3],
                    KitType.values()[i % 4]), Size.values()[i % Size.values().length]);
        }

        assertThat(statementsForFilters()).isEqualTo(few).isPositive();
    }

    @ParameterizedTest
    @ValueSource(strings = {"group=NONE", "categoryId=abc", "audience=BABY", "clearance=maybe", "kitType=NONE",
            "size=HUGE", "q=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void 잘못된_조건은_입력_오류다(String query) throws Exception {
        filters("?" + query).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(query.split("=")[0])));
    }

    private long statementsForFilters() throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        filters("").andExpect(status().isOk());
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }

    private static ProductDetails general(String name, long categoryId, Audience audience) {
        return new ProductDetails(name, "설명", 5000, null, categoryId, audience, false, null, null, null);
    }

    private static ProductDetails kit(String name, long categoryId, Audience audience, KitType type) {
        return new ProductDetails(name, "설명", 8000, null, categoryId, audience, false, "2026-27", type, null);
    }

    private static ResultMatcher categories(String... names) {
        return values("categories[*].name", names);
    }

    private static ResultMatcher clearance(boolean expected) {
        return jsonPath("$.clearance").value(expected);
    }

    private static ResultMatcher audiences(String... audiences) {
        return values("audiences", audiences);
    }

    private static ResultMatcher kitTypes(String... kitTypes) {
        return values("kitTypes", kitTypes);
    }

    private static ResultMatcher sizes(String... sizes) {
        return values("sizes", sizes);
    }

    private static ResultMatcher values(String path, String... expected) {
        Matcher<?> matcher = expected.length == 0 ? empty() : contains(expected);
        return jsonPath("$." + path).value(matcher);
    }

    private ResultActions filters(String query) throws Exception {
        return mvc.perform(get("/api/products/filters" + query));
    }
}
