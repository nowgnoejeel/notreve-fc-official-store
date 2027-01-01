package com.notrevefc.store.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.CsrfCookie;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.catalog.application.BadgeService;
import com.notrevefc.store.catalog.application.CategoryService;
import com.notrevefc.store.catalog.application.PlayerService;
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
class ProductBrowseTest {

    private static final String PRODUCTS = "/api/products";
    private static final String SEASON = "2026-27";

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
    PlayerService playerService;

    @Autowired
    BadgeService badgeService;

    @Autowired
    Inventory inventory;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void 상품을_비운다() {
        StoreTables.clear(jdbc);
    }

    @Test
    void 로그인하지_않아도_판매_중인_상품만_보인다() throws Exception {
        long onSale = onSale("홈", 8000, null);
        long draft = productAdminService.create(training("준비 중", 8000, null), Set.of(Size.M));
        long stopped = onSale("중지", 8000, null);
        productAdminService.changeStatus(stopped, ProductStatus.STOPPED);

        list("").andExpect(status().isOk())
                .andExpect(ids(onSale))
                .andExpect(jsonPath("$.items[0].name").value("홈"))
                .andExpect(jsonPath("$.items[0].imageUrl").value("/images/test-" + onSale + ".png"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.pageSize").value(24))
                .andExpect(jsonPath("$.totalCount").value(1));
        detail(onSale).andExpect(status().isOk());
        for (long id : List.of(draft, stopped, 999_999L)) {
            detail(id).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        }
    }

    @Test
    void 조회가_아닌_요청은_로그인해야_한다() throws Exception {
        mvc.perform(post(PRODUCTS).with(CsrfCookie.csrfCookie())).andExpect(status().isUnauthorized());
    }

    @Test
    void 카테고리와_대상과_사이즈와_유니폼_종류로_거른다() throws Exception {
        long menHome = onSale(kit(KitType.HOME, Audience.MEN, null), Size.M, Size.L);
        long menAway = onSale(kit(KitType.AWAY, Audience.MEN, null), Size.M);
        long kidsHome = onSale(kit(KitType.HOME, Audience.KIDS, null), Size.AGE_7_8);
        long training = onSale("트레이닝", 5000, null);

        list("?categoryId=1").andExpect(ids(kidsHome, menAway, menHome)).andExpect(totalCount(3));
        list("?audience=MEN").andExpect(ids(menAway, menHome));
        list("?size=M").andExpect(ids(training, menAway, menHome));
        list("?kitType=HOME").andExpect(ids(kidsHome, menHome));
        list("?categoryId=1&audience=MEN&size=L&kitType=HOME").andExpect(ids(menHome));
        list("?audience=KIDS&size=L").andExpect(jsonPath("$.items").value(empty())).andExpect(totalCount(0));
        list("?categoryId=999999").andExpect(status().isOk()).andExpect(totalCount(0));
        list("?categoryId=&audience=&size=&kitType=&sort=").andExpect(totalCount(4));
    }

    @Test
    void 묶음과_대상과_클리어런스로_거른다() throws Exception {
        long kit = onSale(kit(KitType.HOME, Audience.MEN, null), Size.M);
        long training = onSale(general("트레이닝", TestCatalog.TRAINING_TOPS, Audience.WOMEN), Size.M);
        long menClothing = onSale(general("남성 티셔츠", TestCatalog.CLOTHING_T_SHIRTS, Audience.MEN), Size.M);
        long womenClothing = onSale(general("여성 티셔츠", TestCatalog.CLOTHING_T_SHIRTS, Audience.WOMEN), Size.M);
        long kidsClothing = onSale(general("키즈 티셔츠", TestCatalog.CLOTHING_T_SHIRTS, Audience.KIDS),
                Size.AGE_7_8);
        long discountedRetro = onSale(new ProductDetails("할인 레트로", "설명", 5000, 4000,
                TestCatalog.RETRO_SHIRTS, null, false, null, null, null), Size.M);
        long clearanceHat = onSale(new ProductDetails("클리어런스 모자", "설명", 5000, 1000,
                TestCatalog.HEADWEAR, null, true, null, null, null), Size.ONE_SIZE);

        list("?group=KITS").andExpect(ids(kit));
        list("?group=TRAINING").andExpect(ids(training));
        list("?audience=MEN").andExpect(ids(menClothing, kit));
        list("?audience=WOMEN").andExpect(ids(womenClothing, training));
        list("?audience=KIDS").andExpect(ids(kidsClothing));
        list("?group=RETRO").andExpect(ids(discountedRetro));
        list("?group=ACCESSORIES").andExpect(ids(clearanceHat));
        list("?clearance=true").andExpect(ids(clearanceHat));
        list("?group=CLOTHING").andExpect(ids(kidsClothing, womenClothing, menClothing));
        list("?group=CLOTHING&audience=WOMEN").andExpect(ids(womenClothing));
        list("?group=&clearance=").andExpect(totalCount(7));
        list("?clearance=false").andExpect(totalCount(7));
    }

    @Test
    void 카테고리를_다른_묶음으로_옮기면_목록에도_반영된다() throws Exception {
        long category = categoryService.add(CategoryGroup.ACCESSORIES, "Water Bottles", ProductType.GENERAL).getId();
        long bottle = onSale(general("물병", category, null), Size.ONE_SIZE);
        list("?group=ACCESSORIES").andExpect(ids(bottle));

        categoryService.change(category, CategoryGroup.TRAINING, "Water Bottles");

        list("?group=ACCESSORIES").andExpect(totalCount(0));
        list("?group=TRAINING").andExpect(ids(bottle));
    }

    @Test
    void 모든_필터와_검색을_함께_적용한다() throws Exception {
        long expected = onSale(clearanceKit("Home Shirt", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME, true),
                Size.M);
        // 아래 상품은 차례로 클리어런스, 카테고리, 대상, 유니폼 종류, 사이즈, 검색어만 맞지 않는다.
        onSale(clearanceKit("Home Shirt", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME, false), Size.M);
        onSale(clearanceKit("Home Shirt", TestCatalog.KIT_SHORTS, Audience.MEN, KitType.HOME, true), Size.M);
        onSale(clearanceKit("Home Shirt", TestCatalog.KIT_SHIRTS, Audience.WOMEN, KitType.HOME, true), Size.M);
        onSale(clearanceKit("Home Shirt", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.AWAY, true), Size.M);
        onSale(clearanceKit("Home Shirt", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME, true), Size.L);
        onSale(clearanceKit("Home Top", TestCatalog.KIT_SHIRTS, Audience.MEN, KitType.HOME, true), Size.M);

        list("?group=KITS&clearance=true&categoryId=1&audience=MEN&kitType=HOME&size=M&q=shirt")
                .andExpect(ids(expected))
                .andExpect(totalCount(1));
        list("?clearance=true&categoryId=999999").andExpect(status().isOk()).andExpect(totalCount(0));
    }

    @Test
    void 상품명_일부로_검색한다() throws Exception {
        long korean = onSale("26-27 홈 유니폼", 8000, null);
        long english = onSale("Away Shirt", 8000, null);

        list("?q=홈").andExpect(ids(korean));
        list("?q= SHIRT ").andExpect(ids(english));
        list("?q=  ").andExpect(ids(english, korean));
        list("?q=없는 상품").andExpect(jsonPath("$.items").value(empty()));
    }

    @Test
    void 특수_문자는_글자_그대로_검색한다() throws Exception {
        long percent = onSale("면 100%", 8000, null);
        long underscore = onSale("a_b", 8000, null);
        long backslash = onSale("a\\b", 8000, null);
        long exclamation = onSale("COME ON!", 8000, null);
        onSale("acb", 8000, null);

        list("?q={q}", "%").andExpect(ids(percent));
        list("?q={q}", "_").andExpect(ids(underscore));
        list("?q={q}", "\\").andExpect(ids(backslash));
        list("?q={q}", "!").andExpect(ids(exclamation));
    }

    @Test
    void 최신순과_가격순으로_정렬한다() throws Exception {
        long discounted = onSale("할인", 8000, 4000);
        long cheap = onSale("정가", 5000, null);
        long expensive = onSale("비쌈", 9000, null);

        list("").andExpect(ids(expensive, cheap, discounted));
        list("?sort=LATEST").andExpect(ids(expensive, cheap, discounted));
        list("?sort=PRICE_ASC").andExpect(ids(discounted, cheap, expensive));
        list("?sort=PRICE_DESC").andExpect(ids(expensive, cheap, discounted));

        productAdminService.change(discounted, training("할인 종료", 8000, null));
        list("?sort=PRICE_ASC").andExpect(ids(cheap, discounted, expensive));
    }

    @ParameterizedTest
    @ValueSource(strings = {"LATEST", "PRICE_ASC", "PRICE_DESC"})
    void 가격이_같아도_페이지_사이에_겹치거나_빠지지_않는다(String sort) throws Exception {
        List<Integer> created = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            created.add((int) onSale("상품 " + i, 8000, null));
        }

        List<Integer> found = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            String body = list("?pageSize=2&sort=" + sort + "&page=" + page).andExpect(totalCount(5))
                    .andReturn().getResponse().getContentAsString();
            found.addAll(JsonPath.<List<Integer>>read(body, "$.items[*].id"));
        }

        // 순서까지 확인해야 우연히 겹치지 않은 결과와 구분된다.
        assertThat(found).containsExactlyElementsOf(sort.equals("PRICE_ASC") ? created : created.reversed());
    }

    @Test
    void 할인_중인_상품은_정가와_할인가를_함께_보여준다() throws Exception {
        long regular = onSale("정가", 8000, null);
        long discounted = onSale("할인", 8000, 4000);

        list("").andExpect(jsonPath("$.items[*].price").value(contains(8000, 8000)))
                .andExpect(jsonPath("$.items[*].salePrice").value(contains(4000, null)));
        detail(discounted).andExpect(jsonPath("$.price").value(8000))
                .andExpect(jsonPath("$.salePrice").value(4000));
        detail(regular).andExpect(jsonPath("$.salePrice").value(nullValue()));
    }

    @Test
    void 모든_사이즈가_없어야_목록에서_품절이다() throws Exception {
        long allSoldOut = onSale(training("전부 품절", 5000, null), Size.S, Size.M);
        long partlySoldOut = onSale(training("일부 품절", 5000, null), Size.S, Size.M);
        long allReserved = onSale(training("전량 선점", 5000, null), Size.S);
        receive(partlySoldOut, Size.M, 1);
        receive(allReserved, Size.S, 2);
        jdbc.update("update stock set reserved = 2 where on_hand = 2");

        list("").andExpect(ids(allReserved, partlySoldOut, allSoldOut))
                .andExpect(jsonPath("$.items[*].soldOut").value(contains(true, false, true)));
    }

    @Test
    void 상세에서_사이즈별_품절을_보여주고_수량은_숨긴다() throws Exception {
        long id = onSale(training("트레이닝", 5000, null), Size.L, Size.S, Size.M);
        receive(id, Size.M, 3);

        String body = detail(id).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("트레이닝"))
                .andExpect(jsonPath("$.description").value("설명"))
                .andExpect(jsonPath("$.category.id").value(4))
                .andExpect(jsonPath("$.category.group").value("TRAINING"))
                .andExpect(jsonPath("$.category.name").value("Tops"))
                .andExpect(jsonPath("$.season").value(nullValue()))
                .andExpect(jsonPath("$.kitType").value(nullValue()))
                .andExpect(jsonPath("$.images").value(contains("/images/test-" + id + ".png")))
                .andExpect(jsonPath("$.variants[*].id").isNotEmpty())
                .andExpect(jsonPath("$.variants[*].size").value(contains("S", "M", "L")))
                .andExpect(jsonPath("$.variants[*].soldOut").value(contains(true, false, true)))
                .andExpect(jsonPath("$.marking").value(nullValue()))
                .andExpect(jsonPath("$.badges").value(empty()))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("onHand", "available", "reserved", "status");
    }

    @Test
    void 이미지는_관리자가_정한_순서로_보여준다() throws Exception {
        long id = onSale("트레이닝", 5000, null);
        jdbc.update("insert into product_image (product_id, file_name, sort_order) values (?, 'first.png', -1)", id);

        list("").andExpect(jsonPath("$.items[0].imageUrl").value("/images/first.png"));
        detail(id).andExpect(jsonPath("$.images").value(contains("/images/first.png", "/images/test-" + id + ".png")));
    }

    @Test
    void 마킹_가능한_유니폼은_현재_선수를_보여준다() throws Exception {
        playerService.add("HARPER", 9);
        long stone = playerService.add("STONE", 1).getId();
        long markable = onSale(kit(KitType.HOME, null, 1500), Size.M);
        long notMarkable = onSale(kit(KitType.AWAY, null, null), Size.M);

        detail(markable).andExpect(jsonPath("$.season").value(SEASON))
                .andExpect(jsonPath("$.kitType").value("HOME"))
                .andExpect(jsonPath("$.marking.price").value(1500))
                .andExpect(jsonPath("$.marking.players[*].name").value(contains("STONE", "HARPER")))
                .andExpect(jsonPath("$.marking.players[*].number").value(contains(1, 9)))
                .andExpect(jsonPath("$.marking.players[0].id").value(stone));
        detail(notMarkable).andExpect(jsonPath("$.marking").value(nullValue()));
    }

    @Test
    void 연결된_배지를_보여준다() throws Exception {
        long league = badgeService.add("Reimerp League Player", 700).getId();
        long campaign = badgeService.add("RL Player And No Room For Racism", 1200).getId();
        long id = onSale(kit(KitType.HOME, null, null), Size.M);
        productAdminService.changeBadges(id, Set.of(league, campaign));

        detail(id).andExpect(jsonPath("$.marking").value(nullValue()))
                .andExpect(jsonPath("$.badges[*].id").value(contains((int) league, (int) campaign)))
                .andExpect(jsonPath("$.badges[*].name").value(
                        contains("Reimerp League Player", "RL Player And No Room For Racism")))
                .andExpect(jsonPath("$.badges[*].price").value(contains(700, 1200)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"group=NONE", "categoryId=abc", "audience=BABY", "size=HUGE", "kitType=NONE",
            "clearance=maybe", "sort=NAME", "page=-1", "pageSize=0",
            "q=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void 잘못된_조건은_입력_오류다(String query) throws Exception {
        list("?" + query).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(query.split("=")[0])));
    }

    @Test
    void 상품이_늘어도_쿼리_수가_같다() throws Exception {
        onSale(kit(KitType.HOME, Audience.MEN, 1500), Size.S, Size.M);
        onSale(kit(KitType.AWAY, Audience.MEN, 1500), Size.S, Size.M);
        long few = statementsForList();
        for (int i = 0; i < 18; i++) {
            onSale(kit(KitType.HOME, Audience.MEN, 1500), Size.S, Size.M);
        }

        assertThat(statementsForList()).isEqualTo(few).isPositive();
    }

    private long statementsForList() throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        list("").andExpect(status().isOk());
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }

    private long onSale(String name, int price, Integer salePrice) {
        return onSale(training(name, price, salePrice), Size.M);
    }

    private long onSale(ProductDetails details, Size... sizes) {
        return testCatalog.onSale(details, sizes);
    }

    private void receive(long productId, Size size, int quantity) {
        inventory.receive(testCatalog.variantId(productId, size), quantity, "입고", null);
    }

    private static ProductDetails training(String name, int price, Integer salePrice) {
        return new ProductDetails(name, "설명", price, salePrice, TestCatalog.TRAINING_TOPS, null, false, null,
                null, null);
    }

    private static ProductDetails kit(KitType type, Audience audience, Integer markingPrice) {
        return new ProductDetails(type + " 유니폼", "설명", 8000, null, TestCatalog.KIT_SHIRTS, audience, false,
                SEASON, type, markingPrice);
    }

    private static ProductDetails general(String name, long categoryId, Audience audience) {
        return new ProductDetails(name, "설명", 5000, null, categoryId, audience, false, null, null, null);
    }

    private static ProductDetails clearanceKit(String name, long categoryId, Audience audience, KitType type,
            boolean clearance) {
        return new ProductDetails(name, "설명", 8000, 4000, categoryId, audience, clearance, SEASON, type, null);
    }

    private static ResultMatcher ids(long... ids) {
        Integer[] expected = Arrays.stream(ids).mapToObj(id -> (int) id).toArray(Integer[]::new);
        return jsonPath("$.items[*].id").value(contains(expected));
    }

    private static ResultMatcher totalCount(int count) {
        return jsonPath("$.totalCount").value(count);
    }

    private ResultActions list(String query, Object... variables) throws Exception {
        return mvc.perform(get(PRODUCTS + query, variables));
    }

    private ResultActions detail(long id) throws Exception {
        return mvc.perform(get(PRODUCTS + "/" + id));
    }
}
