package com.notrevefc.store.cart;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static com.notrevefc.store.TestCatalog.kit;
import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestLogin;
import com.notrevefc.store.TestLogin.Session;
import com.notrevefc.store.catalog.application.BadgeService;
import com.notrevefc.store.catalog.application.PlayerService;
import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.member.Role;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class CartTest {

    private static final String CART = "/api/cart";
    private static final String ITEMS = "/api/cart/items";
    private static final String LEAGUE = "Premier League Player";
    private static final String LEAGUE_CAMPAIGN = "PL Player And No Room For Racism";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestLogin testLogin;

    @Autowired
    TestCatalog testCatalog;

    @Autowired
    ProductAdminService productAdminService;

    @Autowired
    PlayerService playerService;

    @Autowired
    BadgeService badgeService;

    @Autowired
    Cart cart;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    private Session session;

    @BeforeEach
    void 비우고_고객으로_로그인한다() throws Exception {
        StoreTables.clear(jdbc);
        session = testLogin.loginOnly(Role.CUSTOMER);
    }

    @Test
    void 선수와_배지를_골라_담는다() throws Exception {
        long product = testCatalog.onSale(kit(8000, 4000, 1500), Size.M);
        long variant = testCatalog.variantId(product, Size.M);
        long player = playerService.add("NDIAYE", 10).getId();
        long badge = linkedBadge(product, LEAGUE, 700);

        add(variant, 2, player(player), badge).andExpect(status().isCreated())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.itemsAmount").value(12400));

        cart().andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").isNumber())
                .andExpect(jsonPath("$.items[0].productId").value(product))
                .andExpect(jsonPath("$.items[0].productName").value("홈 유니폼"))
                .andExpect(jsonPath("$.items[0].imageUrl").value("/images/test-" + product + ".png"))
                .andExpect(jsonPath("$.items[0].variantId").value(variant))
                .andExpect(jsonPath("$.items[0].size").value("M"))
                .andExpect(jsonPath("$.items[0].price").value(8000))
                .andExpect(jsonPath("$.items[0].salePrice").value(4000))
                .andExpect(jsonPath("$.items[0].marking.playerId").value(player))
                .andExpect(jsonPath("$.items[0].marking.name").value("NDIAYE"))
                .andExpect(jsonPath("$.items[0].marking.number").value(10))
                .andExpect(jsonPath("$.items[0].marking.price").value(1500))
                .andExpect(jsonPath("$.items[0].badge.id").value(badge))
                .andExpect(jsonPath("$.items[0].badge.name").value(LEAGUE))
                .andExpect(jsonPath("$.items[0].badge.price").value(700))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].amount").value(12400))
                .andExpect(jsonPath("$.items[0].onSale").value(true))
                .andExpect(jsonPath("$.itemsAmount").value(12400));
    }

    @Test
    void 이름과_번호를_직접_입력해_담는다() throws Exception {
        long variant = kitVariant();

        add(variant, 1, custom("O'NEIL", 1), null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].marking.playerId").value(nullValue()))
                .andExpect(jsonPath("$.items[0].marking.name").value("O'NEIL"))
                .andExpect(jsonPath("$.items[0].marking.number").value(1))
                .andExpect(jsonPath("$.items[0].amount").value(9500));
        add(variant, 1, custom("ABCDEFGHIJKL", 99), null).andExpect(status().isCreated());

        for (String marking : List.of(custom("oneil", 1), custom("손흥민", 1), custom("ABCDEFGHIJKLM", 1),
                custom("-ONEIL", 1), custom(" ", 1), custom("O'NEIL", 0), custom("O'NEIL", 100))) {
            add(variant, 1, marking, null).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }
        cart().andExpect(jsonPath("$.items.length()").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"playerId\": 1, \"name\": \"O'NEIL\", \"number\": 9}",
            "{\"playerId\": 1, \"number\": 9}", "{\"name\": \"O'NEIL\"}", "{\"number\": 9}", "{}"})
    void 마킹은_선수와_직접_입력_중_하나만_고른다(String marking) throws Exception {
        add(kitVariant(), 1, marking, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains("marking")));
    }

    @Test
    void 배지만_붙일_수_있다() throws Exception {
        long product = testCatalog.onSale(kit(8000, null, null), Size.M);
        long badge = linkedBadge(product, LEAGUE, 700);

        add(testCatalog.variantId(product, Size.M), 1, null, badge).andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].marking").value(nullValue()))
                .andExpect(jsonPath("$.items[0].badge.id").value(badge))
                .andExpect(jsonPath("$.items[0].amount").value(8700));
    }

    @Test
    void 붙일_수_없는_마킹과_배지는_거절한다() throws Exception {
        long player = playerService.add("NDIAYE", 10).getId();
        long training = testCatalog.variantId(testCatalog.onSale(training(5000), Size.M), Size.M);
        long kit = kitVariant();
        long notLinked = badgeService.add(LEAGUE, 700).getId();

        for (String marking : List.of(player(player), custom("O'NEIL", 9))) {
            add(training, 1, marking, null).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("MARKING_NOT_AVAILABLE"));
        }
        add(kit, 1, player(999_999), null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));
        for (long badge : List.of(notLinked, 999_999L)) {
            add(kit, 1, null, badge).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("BADGE_NOT_AVAILABLE"));
        }
        cart().andExpect(jsonPath("$.items").value(empty())).andExpect(jsonPath("$.itemsAmount").value(0));
    }

    @Test
    void 판매_중이_아닌_상품은_담을_수_없다() throws Exception {
        long draft = productAdminService.create(training(5000), Set.of(Size.M));
        long stopped = testCatalog.onSale(training(5000), Size.M);
        productAdminService.changeStatus(stopped, ProductStatus.STOPPED);

        for (long variant : List.of(testCatalog.variantId(draft, Size.M), testCatalog.variantId(stopped, Size.M),
                999_999L)) {
            add(variant, 1, null, null).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("VARIANT_NOT_FOUND"));
        }
    }

    @Test
    void 같은_항목은_수량을_더하고_다르면_나눈다() throws Exception {
        long product = testCatalog.onSale(kit(8000, null, 1500), Size.M, Size.L);
        long variant = testCatalog.variantId(product, Size.M);
        long league = badgeService.add(LEAGUE, 700).getId();
        long campaign = badgeService.add(LEAGUE_CAMPAIGN, 1200).getId();
        productAdminService.changeBadges(product, Set.of(league, campaign));
        long player = playerService.add("NDIAYE", 10).getId();

        add(variant, 1, player(player), league);
        add(variant, 2, player(player), league).andExpect(jsonPath("$.items[*].quantity").value(contains(3)));

        add(variant, 1, player(player), campaign);
        add(variant, 1, player(player), null);
        add(variant, 1, custom("NDIAYE", 10), league);
        add(variant, 1, custom("NDIAYE", 11), league);
        add(variant, 1, custom("GUEYE", 10), league);
        add(variant, 1, null, league);
        add(variant, 1, null, null);
        add(testCatalog.variantId(product, Size.L), 1, player(player), league);
        cart().andExpect(jsonPath("$.items[*].quantity").value(contains(3, 1, 1, 1, 1, 1, 1, 1, 1)));

        add(variant, 1, null, null).andExpect(
                jsonPath("$.items[*].quantity").value(contains(3, 1, 1, 1, 1, 1, 1, 2, 1)));
    }

    @Test
    void 한도를_넘으면_거절한다() throws Exception {
        long variant = kitVariant();
        for (int quantity : List.of(0, 11)) {
            add(variant, quantity, null, null).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[*].field").value(contains("quantity")));
        }

        add(variant, 6, null, null).andExpect(status().isCreated());
        add(variant, 5, null, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CART_QUANTITY_EXCEEDED"));
        cart().andExpect(jsonPath("$.items[*].quantity").value(contains(6)));

        for (int number = 1; number <= 19; number++) {
            add(variant, 1, custom("O'NEIL", number), null).andExpect(status().isCreated());
        }
        add(variant, 1, custom("O'NEIL", 20), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CART_ITEM_LIMIT_EXCEEDED"));
        // 항목이 가득 차도 이미 담은 항목의 수량은 늘릴 수 있다.
        add(variant, 4, null, null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.items[0].quantity").value(10));
    }

    @Test
    void 동시에_담아도_한_항목에_수량이_맞는다() throws Exception {
        long variant = kitVariant();

        List<Integer> statuses = Concurrently.send(5, () -> add(variant, 1, custom("O'NEIL", 9), null));

        assertThat(statuses).containsOnly(201);
        cart().andExpect(jsonPath("$.items[*].quantity").value(contains(5)));
    }

    /** 장바구니를 쓴 적 없는 회원의 첫 요청이 되돌아가는 동안 담기 요청이 여러 개 기다린다. */
    @Test
    void 첫_요청이_실패해도_기다리던_담기는_성공한다() throws Exception {
        long variant = kitVariant();

        try (var executor = Executors.newFixedThreadPool(3)) {
            List<Future<ResultActions>> requests = transaction.execute(status -> {
                assertThat(cart.lockLines(session.memberId())).isEmpty();
                List<Future<ResultActions>> waiting = Stream.generate(
                        () -> executor.submit(() -> add(variant, 1, null, null))).limit(3).toList();
                for (Future<ResultActions> request : waiting) {
                    assertThatThrownBy(() -> request.get(500, TimeUnit.MILLISECONDS))
                            .isInstanceOf(TimeoutException.class);
                }
                status.setRollbackOnly();
                return waiting;
            });

            for (Future<ResultActions> request : requests) {
                request.get().andExpect(status().isCreated());
            }
        }
        cart().andExpect(jsonPath("$.items[*].quantity").value(contains(3)));
    }

    @Test
    void 장바구니를_잠그면_변경이_기다린다() throws Exception {
        long variant = kitVariant();
        add(variant, 1, null, null);

        try (var executor = Executors.newSingleThreadExecutor()) {
            Future<ResultActions> request = transaction.execute(status -> {
                assertThat(cart.lockLines(session.memberId())).singleElement()
                        .satisfies(line -> assertThat(line.quantity()).isEqualTo(1));
                Future<ResultActions> waiting = executor.submit(() -> add(variant, 1, null, null));
                assertThatThrownBy(() -> waiting.get(500, TimeUnit.MILLISECONDS))
                        .isInstanceOf(TimeoutException.class);
                return waiting;
            });

            request.get().andExpect(status().isCreated());
        }
        assertThat(cart.lines(session.memberId())).singleElement().satisfies(line -> {
            assertThat(line.selection().variantId()).isEqualTo(variant);
            assertThat(line.quantity()).isEqualTo(2);
        });
    }

    @Test
    void 수량을_바꾸고_지운다() throws Exception {
        long item = addedId(kitVariant());

        change(item, 10).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(10))
                .andExpect(jsonPath("$.itemsAmount").value(80000));
        for (int quantity : List.of(0, 11)) {
            change(item, quantity).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }

        remove(item).andExpect(status().isNoContent());
        cart().andExpect(jsonPath("$.items").value(empty()));
        for (ResultActions result : List.of(change(item, 1), remove(item))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CART_ITEM_NOT_FOUND"));
        }
    }

    @Test
    void 다른_회원의_항목은_바꿀_수_없다() throws Exception {
        long item = addedId(kitVariant());
        long owner = session.memberId();
        session = testLogin.loginOnly(Role.CUSTOMER);

        for (ResultActions result : List.of(change(item, 5), remove(item))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CART_ITEM_NOT_FOUND"));
        }
        cart().andExpect(jsonPath("$.items").value(empty()));
        assertThat(cart.lines(owner)).singleElement()
                .satisfies(line -> assertThat(line.quantity()).isEqualTo(1));
    }

    @Test
    void 주문한_수량만_장바구니에서_뺀다() throws Exception {
        long variant = kitVariant();
        long ordered = addedItem(variant, 3, 1);
        long orderedAll = addedItem(variant, 2, 2);
        long reduced = addedItem(variant, 1, 3);
        long notOrdered = addedItem(variant, 1, 4);
        long member = session.memberId();
        session = testLogin.loginOnly(Role.CUSTOMER);
        long others = addedItem(variant, 2, 1);

        // reduced는 주문한 뒤 수량을 줄인 항목이고, 999_999는 이미 지운 항목이다.
        transaction.executeWithoutResult(status -> cart.removeOrdered(member,
                Map.of(ordered, 2, orderedAll, 2, reduced, 2, others, 1, 999_999L, 1)));

        assertThat(cart.lines(member)).extracting(CartLine::id, CartLine::quantity)
                .containsExactly(tuple(ordered, 1), tuple(notOrdered, 1));
        assertThat(cart.lines(session.memberId())).extracting(CartLine::id, CartLine::quantity)
                .containsExactly(tuple(others, 2));
    }

    @Test
    void 트랜잭션_없이_주문한_항목을_뺄_수_없다() {
        assertThatThrownBy(() -> cart.removeOrdered(session.memberId(), Map.of(1L, 1)))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void 담은_뒤_살_수_없게_된_항목을_알려준다() throws Exception {
        long stopped = testCatalog.onSale(kit(8000, null, 1500), Size.M);
        long notMarkable = testCatalog.onSale(kit(8000, null, 1500), Size.M);
        long kit = testCatalog.onSale(kit(8000, null, 1500), Size.M);
        long variant = testCatalog.variantId(kit, Size.M);
        long left = playerService.add("NDIAYE", 10).getId();
        long renumbered = playerService.add("GUEYE", 27).getId();
        long unlinked = badgeService.add(LEAGUE, 700).getId();
        long deleted = badgeService.add(LEAGUE_CAMPAIGN, 1200).getId();
        productAdminService.changeBadges(kit, Set.of(unlinked, deleted));
        add(testCatalog.variantId(stopped, Size.M), 1, null, null);
        add(testCatalog.variantId(notMarkable, Size.M), 1, custom("O'NEIL", 9), null);
        add(variant, 1, player(left), null);
        add(variant, 1, player(renumbered), null);
        add(variant, 1, null, unlinked);
        add(variant, 1, null, deleted);
        add(variant, 1, custom("O'NEIL", 9), null).andExpect(jsonPath("$.items.length()").value(7));

        productAdminService.changeStatus(stopped, ProductStatus.STOPPED);
        productAdminService.change(notMarkable, kit(8000, null, null));
        playerService.delete(left);
        playerService.change(renumbered, "GUEYE", 5);
        productAdminService.changeBadges(kit, Set.of());
        badgeService.delete(deleted);

        cart().andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].onSale").value(
                        contains(false, false, false, false, false, false, true)))
                .andExpect(jsonPath("$.items[2].marking.name").value("NDIAYE"))
                .andExpect(jsonPath("$.items[3].marking.number").value(27))
                .andExpect(jsonPath("$.items[4].badge.name").value(LEAGUE))
                .andExpect(jsonPath("$.items[5].badge.id").value(deleted))
                .andExpect(jsonPath("$.items[5].badge.name").value(nullValue()))
                .andExpect(jsonPath("$.itemsAmount").value(9500));
    }

    @Test
    void 가격이_바뀌면_현재_가격으로_보여준다() throws Exception {
        long product = testCatalog.onSale(kit(8000, null, 1500), Size.M);
        add(testCatalog.variantId(product, Size.M), 2, null, null)
                .andExpect(jsonPath("$.itemsAmount").value(16000));

        productAdminService.change(product, kit(9000, null, 1500));

        cart().andExpect(jsonPath("$.items[0].price").value(9000))
                .andExpect(jsonPath("$.items[0].amount").value(18000))
                .andExpect(jsonPath("$.itemsAmount").value(18000));
    }

    @Test
    void 항목이_늘어도_쿼리_수가_같다() throws Exception {
        for (int number = 1; number <= 2; number++) {
            addMarkedKit(number);
        }
        long few = statementsForCart();
        for (int number = 3; number <= 10; number++) {
            addMarkedKit(number);
        }

        assertThat(statementsForCart()).isEqualTo(few).isPositive();
    }

    @Test
    void 로그인해야_쓸_수_있다() throws Exception {
        for (MockHttpServletRequestBuilder request : List.of(get(CART), post(ITEMS), put(ITEMS + "/1"),
                delete(ITEMS + "/1"))) {
            mvc.perform(request.with(csrfCookie())).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("LOGIN_REQUIRED"));
        }
    }

    /** 상품, 선수, 배지가 모두 다른 항목을 담는다. */
    private void addMarkedKit(int number) throws Exception {
        long product = testCatalog.onSale(kit(8000, null, 1500), Size.M);
        long player = playerService.add("PLAYER", number).getId();
        long badge = linkedBadge(product, "배지 " + number, 700);
        add(testCatalog.variantId(product, Size.M), 1, player(player), badge).andExpect(status().isCreated());
    }

    private long statementsForCart() throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        cart().andExpect(status().isOk());
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }

    private long kitVariant() {
        return testCatalog.variantId(testCatalog.onSale(kit(8000, null, 1500), Size.M), Size.M);
    }

    private long linkedBadge(long productId, String name, int price) {
        long badge = badgeService.add(name, price).getId();
        productAdminService.changeBadges(productId, Set.of(badge));
        return badge;
    }

    private static String player(long playerId) {
        return "{\"playerId\": %d}".formatted(playerId);
    }

    private static String custom(String name, int number) {
        return "{\"name\": \"%s\", \"number\": %d}".formatted(name, number);
    }

    private ResultActions cart() throws Exception {
        return mvc.perform(get(CART).cookie(session.cookie()));
    }

    private ResultActions add(long variantId, int quantity, String marking, Long badgeId) throws Exception {
        return send(post(ITEMS), """
                {"variantId": %d, "quantity": %d, "marking": %s, "badgeId": %s}
                """.formatted(variantId, quantity, marking, badgeId));
    }

    private long addedId(long variantId) throws Exception {
        String body = add(variantId, 1, null, null).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(body, "$.items[0].id").longValue();
    }

    /** 번호로 구분되는 항목을 담고 ID를 반환한다. */
    private long addedItem(long variantId, int quantity, int number) throws Exception {
        add(variantId, quantity, custom("O'NEIL", number), null).andExpect(status().isCreated());
        return cart.lines(session.memberId()).getLast().id();
    }

    private ResultActions change(long id, int quantity) throws Exception {
        return send(put(ITEMS + "/" + id), "{\"quantity\": %d}".formatted(quantity));
    }

    private ResultActions remove(long id) throws Exception {
        return mvc.perform(delete(ITEMS + "/" + id).with(csrfCookie()).cookie(session.cookie()));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.with(csrfCookie()).cookie(session.cookie())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
