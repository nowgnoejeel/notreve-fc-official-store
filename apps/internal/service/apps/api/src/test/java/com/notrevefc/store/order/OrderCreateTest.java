package com.notrevefc.store.order;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static com.notrevefc.store.TestCatalog.kit;
import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.cart.Cart;
import com.notrevefc.store.cart.CartLine;
import com.notrevefc.store.cart.application.CartService;
import com.notrevefc.store.catalog.MarkingChoice;
import com.notrevefc.store.catalog.application.BadgeService;
import com.notrevefc.store.catalog.application.PlayerService;
import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.inventory.StockLevel;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.application.AddressService;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@IntegrationTest
class OrderCreateTest {

    private static final int UK_FEE = 495;
    private static final MarkingChoice ONEIL = new MarkingChoice(null, "O'NEIL", 9);

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestCatalog testCatalog;

    @Autowired
    MemberRepository members;

    @Autowired
    AddressService addressService;

    @Autowired
    ProductAdminService productAdminService;

    @Autowired
    PlayerService playerService;

    @Autowired
    BadgeService badgeService;

    @Autowired
    CartService cartService;

    @Autowired
    Cart cart;

    @Autowired
    Inventory inventory;

    private Customer fan;

    @BeforeEach
    void 비우고_고객을_만든다() {
        StoreTables.clear(jdbc);
        jdbc.update("delete from member");
        fan = customer("fan");
    }

    /** 다른 테스트가 회원을 지울 수 있도록 배송지를 남기지 않는다. */
    @AfterEach
    void 배송지를_비운다() {
        jdbc.update("update member set default_address_id = null");
        jdbc.update("delete from member_address");
    }

    @Test
    void 주문_확인에서_배송비와_총액을_보여준다() throws Exception {
        long variant = trainingVariant(12000, 5);
        long france = address(fan.id(), "FR");
        long korea = address(fan.id(), "KR");
        long item = add(fan, variant, 1);

        checkout(fan, fan.addressId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].cartItemId").value(item))
                .andExpect(jsonPath("$.items[0].productName").value("트레이닝"))
                .andExpect(jsonPath("$.items[0].size").value("M"))
                .andExpect(jsonPath("$.items[0].marking").value(nullValue()))
                .andExpect(jsonPath("$.items[0].badge").value(nullValue()))
                .andExpect(jsonPath("$.items[0].quantity").value(1))
                .andExpect(jsonPath("$.items[0].amount").value(12000))
                .andExpect(jsonPath("$.items[0].status").value("ORDERABLE"))
                .andExpect(jsonPath("$.itemsAmount").value(12000))
                .andExpect(jsonPath("$.shippingFee").value(495))
                .andExpect(jsonPath("$.totalAmount").value(12495))
                .andExpect(jsonPath("$.customised").value(false))
                .andExpect(jsonPath("$.orderable").value(true));
        checkout(fan, france).andExpect(jsonPath("$.shippingFee").value(1000))
                .andExpect(jsonPath("$.totalAmount").value(13000));
        checkout(fan, korea).andExpect(jsonPath("$.shippingFee").value(1500))
                .andExpect(jsonPath("$.totalAmount").value(13500));
    }

    @Test
    void 주문_확인에서_살_수_없는_항목을_알려준다() throws Exception {
        long product = kitProduct();
        long variant = testCatalog.variantId(product, Size.M);
        receive(variant, 3);
        long stopped = testCatalog.onSale(training(5000), Size.M);
        long available = trainingVariant(1000, 5);
        cartService.add(fan.id(), variant, ONEIL, badge(product), 2);
        add(fan, variant, 2);
        add(fan, testCatalog.variantId(stopped, Size.M), 1);
        add(fan, available, 1);
        productAdminService.changeStatus(stopped, ProductStatus.STOPPED);

        checkout(fan, fan.addressId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].status").value(
                        contains("OUT_OF_STOCK", "OUT_OF_STOCK", "NOT_ON_SALE", "ORDERABLE")))
                .andExpect(jsonPath("$.items[0].marking.name").value("O'NEIL"))
                .andExpect(jsonPath("$.items[0].marking.number").value(9))
                .andExpect(jsonPath("$.items[0].marking.price").value(1500))
                .andExpect(jsonPath("$.items[0].badge.name").value("Premier League Player"))
                .andExpect(jsonPath("$.items[0].badge.price").value(700))
                .andExpect(jsonPath("$.itemsAmount").value(20400 + 16000 + 1000))
                .andExpect(jsonPath("$.customised").value(true))
                .andExpect(jsonPath("$.orderable").value(false));
    }

    @Test
    void 주문하면_재고를_선점하고_10분_뒤를_만료_시각으로_정한다() throws Exception {
        long product = testCatalog.onSale(kit(8000, 4000, 1500), Size.M);
        long variant = testCatalog.variantId(product, Size.M);
        receive(variant, 5);
        long player = playerService.add("NDIAYE", 10).getId();
        cartService.add(fan.id(), variant, new MarkingChoice(player, null, null), badge(product), 2);
        List<CartLine> lines = cart.lines(fan.id());

        String body = order(fan, "key-1", 12400 + UK_FEE, true).andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value(matchesPattern("[0-9]{6}-[2-9A-HJ-NP-Z]{8}")))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].productId").value(product))
                .andExpect(jsonPath("$.items[0].productName").value("홈 유니폼"))
                .andExpect(jsonPath("$.items[0].size").value("M"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(4000))
                .andExpect(jsonPath("$.items[0].marking.name").value("NDIAYE"))
                .andExpect(jsonPath("$.items[0].marking.number").value(10))
                .andExpect(jsonPath("$.items[0].marking.price").value(1500))
                .andExpect(jsonPath("$.items[0].badge.name").value("Premier League Player"))
                .andExpect(jsonPath("$.items[0].badge.price").value(700))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].amount").value(12400))
                .andExpect(jsonPath("$.itemsAmount").value(12400))
                .andExpect(jsonPath("$.shippingFee").value(UK_FEE))
                .andExpect(jsonPath("$.totalAmount").value(12400 + UK_FEE))
                .andExpect(jsonPath("$.address.recipient").value("Alex Smith"))
                .andExpect(jsonPath("$.address.countryCode").value("GB"))
                .andExpect(jsonPath("$.address.postalCode").value("L4 4EL"))
                .andReturn().getResponse().getContentAsString();

        Instant createdAt = Instant.parse(JsonPath.read(body, "$.createdAt"));
        Instant expiresAt = Instant.parse(JsonPath.read(body, "$.expiresAt"));
        assertThat(Duration.between(createdAt, expiresAt)).isEqualTo(Duration.ofMinutes(10));
        assertThat(level(variant)).isEqualTo(new StockLevel(5, 2));
        assertThat(cart.lines(fan.id())).isEqualTo(lines);
        assertThat(jdbc.queryForMap("select * from order_status_change"))
                .containsEntry("from_status", null)
                .containsEntry("to_status", "PENDING_PAYMENT")
                .containsEntry("reason", null)
                .containsEntry("member_id", fan.id());
    }

    @Test
    void 주문_내용은_나중에_바뀌지_않는다() throws Exception {
        long product = kitProduct();
        long variant = testCatalog.variantId(product, Size.M);
        receive(variant, 5);
        long player = playerService.add("NDIAYE", 10).getId();
        long badge = badge(product);
        cartService.add(fan.id(), variant, new MarkingChoice(player, null, null), badge, 1);
        order(fan, "key-1", 10200 + UK_FEE, true).andExpect(status().isCreated());
        List<Map<String, Object>> order = jdbc.queryForList("select * from orders");
        List<Map<String, Object>> items = jdbc.queryForList("select * from order_item");

        productAdminService.change(product, kit(9000, 100, 2000));
        jdbc.update("update product set name = '새 이름' where id = ?", product);
        playerService.delete(player);
        badgeService.change(badge, "새 배지", 900);
        addressService.delete(fan.id(), fan.addressId());

        assertThat(jdbc.queryForList("select * from orders")).isEqualTo(order).hasSize(1);
        assertThat(jdbc.queryForList("select * from order_item")).isEqualTo(items).hasSize(1);
    }

    @Test
    void 같은_키로_다시_요청하면_기존_주문을_돌려준다() throws Exception {
        long variant = trainingVariant(5000, 100);
        add(fan, variant, 1);
        String first = order(fan, "key-1", 5000 + UK_FEE, false).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        // 그사이 장바구니와 요청 내용이 달라져도 같은 키면 기존 주문이다.
        add(fan, variant, 1);
        order(fan, "key-1", 1, false).andExpect(status().isOk()).andExpect(content().json(first));
        assertThat(orderCount()).isEqualTo(1);
        assertThat(level(variant).reserved()).isEqualTo(1);

        order(fan, "KEY-1", 10000 + UK_FEE, false).andExpect(status().isCreated());

        Customer other = customer("other");
        add(other, variant, 1);
        order(other, "key-1", 5000 + UK_FEE, false).andExpect(status().isCreated());
        assertThat(orderCount()).isEqualTo(3);
    }

    @Test
    void 같은_키로_동시에_요청해도_주문은_1건이다() throws Exception {
        long variant = trainingVariant(5000, 100);
        add(fan, variant, 1);

        List<MockHttpServletResponse> responses = Concurrently.send(10,
                number -> order(fan, "key-1", 5000 + UK_FEE, false));

        assertThat(responses).extracting(MockHttpServletResponse::getStatus)
                .containsOnly(200, 201)
                .containsOnlyOnce(201);
        Set<String> orderNumbers = new HashSet<>();
        for (MockHttpServletResponse response : responses) {
            orderNumbers.add(JsonPath.read(response.getContentAsString(), "$.orderNumber"));
        }
        assertThat(orderNumbers).hasSize(1);
        assertThat(orderCount()).isEqualTo(1);
        assertThat(level(variant).reserved()).isEqualTo(1);
        assertThat(stockChangeCount("RESERVATION")).isEqualTo(1);
    }

    @Test
    void 중복_방지_키가_없거나_잘못되면_입력_오류다() throws Exception {
        add(fan, trainingVariant(5000, 5), 1);
        String body = body(fan.addressId(), 5000 + UK_FEE, false);

        expectInvalidInput(send(fan, post("/api/orders"), body));
        for (String key : List.of("", " ", "a".repeat(65), "한글", "key_1")) {
            expectInvalidInput(order(fan, key, 5000 + UK_FEE, false));
        }
        assertThat(orderCount()).isZero();

        order(fan, "a".repeat(64), 5000 + UK_FEE, false).andExpect(status().isCreated());
    }

    @Test
    void 필요한_값이_없으면_입력_오류다() throws Exception {
        expectInvalidInput(perform(fan, get("/api/checkout")));
        expectInvalidInput(send(fan, post("/api/orders").header("Idempotency-Key", "key-1"), "{}"));
    }

    @Test
    void 재고_1개에_동시_100명이_주문하면_1건만_성공한다() throws Exception {
        long variant = trainingVariant(5000, 1);
        List<Customer> customers = customers(100);
        for (Customer customer : customers) {
            add(customer, variant, 1);
        }

        List<MockHttpServletResponse> responses = Concurrently.send(100,
                number -> order(customers.get(number), "key-1", 5000 + UK_FEE, false));

        List<Integer> statuses = responses.stream().map(MockHttpServletResponse::getStatus).toList();
        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(99);
        for (MockHttpServletResponse response : responses) {
            if (response.getStatus() == 409) {
                assertThat(JsonPath.<String>read(response.getContentAsString(), "$.code")).isEqualTo("OUT_OF_STOCK");
            }
        }
        assertThat(level(variant)).isEqualTo(new StockLevel(1, 1));
        assertThat(orderCount()).isEqualTo(1);
    }

    @Test
    void 부족한_항목을_모두_알려준다() throws Exception {
        long enough = trainingVariant(1000, 5);
        long few = trainingVariant(1000, 1);
        long none = trainingVariant(1000, 0);
        long fewItem = add(fan, few, 2);
        add(fan, enough, 1);
        long noneItem = add(fan, none, 1);

        order(fan, "key-1", 4000 + UK_FEE, false).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.cartItemIds").value(contains((int) fewItem, (int) noneItem)));

        for (long variant : List.of(enough, few, none)) {
            assertThat(level(variant).reserved()).isZero();
        }
        assertThat(orderCount()).isZero();
    }

    @Test
    void 같은_사이즈는_합쳐서_재고를_확인한다() throws Exception {
        long variant = testCatalog.variantId(kitProduct(), Size.M);
        receive(variant, 3);
        cartService.add(fan.id(), variant, ONEIL, null, 2);
        cartService.add(fan.id(), variant, new MarkingChoice(null, "SMITH", 7), null, 2);
        List<Integer> items = cart.lines(fan.id()).stream().map(line -> (int) line.id()).toList();

        order(fan, "key-1", 38000 + UK_FEE, true).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.cartItemIds").value(contains(items.toArray())));

        receive(variant, 1);
        order(fan, "key-1", 38000 + UK_FEE, true).andExpect(status().isCreated());
        assertThat(level(variant)).isEqualTo(new StockLevel(4, 4));
    }

    @Test
    void 본_금액과_다르면_주문하지_않는다() throws Exception {
        long product = testCatalog.onSale(training(5000), Size.M);
        long variant = testCatalog.variantId(product, Size.M);
        receive(variant, 5);
        add(fan, variant, 1);
        productAdminService.change(product, training(6000));

        order(fan, "key-1", 5000 + UK_FEE, false).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_AMOUNT_CHANGED"))
                .andExpect(jsonPath("$.totalAmount").value(6000 + UK_FEE));

        assertThat(orderCount()).isZero();
        assertThat(level(variant).reserved()).isZero();
    }

    @Test
    void 마킹이나_배지가_있으면_동의해야_한다() throws Exception {
        long product = kitProduct();
        long variant = testCatalog.variantId(product, Size.M);
        receive(variant, 10);
        long badge = badge(product);

        cartService.add(fan.id(), variant, ONEIL, null, 1);
        expectAgreementRequired(order(fan, "key-1", 9500 + UK_FEE, false));
        order(fan, "key-1", 9500 + UK_FEE, true).andExpect(status().isCreated());
        assertThat(agreedAt(fan)).isNotNull();

        Customer badgeOnly = customer("badge");
        cartService.add(badgeOnly.id(), variant, null, badge, 1);
        expectAgreementRequired(order(badgeOnly, "key-1", 8700 + UK_FEE, false));
        order(badgeOnly, "key-1", 8700 + UK_FEE, true).andExpect(status().isCreated());
        assertThat(agreedAt(badgeOnly)).isNotNull();

        Customer plain = customer("plain");
        add(plain, variant, 1);
        order(plain, "key-1", 8000 + UK_FEE, false).andExpect(status().isCreated());
        assertThat(agreedAt(plain)).isNull();
    }

    @Test
    void 살_수_없는_항목이_있으면_주문하지_않는다() throws Exception {
        long stopped = testCatalog.onSale(training(5000), Size.M);
        receive(testCatalog.variantId(stopped, Size.M), 5);
        add(fan, trainingVariant(1000, 5), 1);
        long item = add(fan, testCatalog.variantId(stopped, Size.M), 1);
        productAdminService.changeStatus(stopped, ProductStatus.STOPPED);

        order(fan, "key-1", 6000 + UK_FEE, false).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CART_ITEM_NOT_ON_SALE"))
                .andExpect(jsonPath("$.cartItemIds").value(contains((int) item)));
        assertThat(orderCount()).isZero();
    }

    @Test
    void 빈_장바구니와_다른_회원의_배송지는_거절한다() throws Exception {
        for (ResultActions result : List.of(order(fan, "key-1", UK_FEE, false), checkout(fan, fan.addressId()))) {
            result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CART_EMPTY"));
        }

        add(fan, trainingVariant(5000, 5), 1);
        long others = customer("other").addressId();
        for (ResultActions result : List.of(
                send(fan, post("/api/orders").header("Idempotency-Key", "key-1"), body(others, 5000 + UK_FEE, false)),
                checkout(fan, others))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ADDRESS_NOT_FOUND"));
        }
        assertThat(orderCount()).isZero();
    }

    @Test
    void 다시_주문하면_이전_결제_대기_주문을_취소한다() throws Exception {
        long variant = trainingVariant(5000, 1);
        add(fan, variant, 1);
        String first = orderNumber(order(fan, "key-1", 5000 + UK_FEE, false));

        checkout(fan, fan.addressId()).andExpect(jsonPath("$.orderable").value(true));
        Customer other = customer("other");
        add(other, variant, 1);
        checkout(other, other.addressId()).andExpect(jsonPath("$.items[0].status").value("OUT_OF_STOCK"));
        String second = orderNumber(order(fan, "key-2", 5000 + UK_FEE, false));

        assertThat(statusOf(first)).isEqualTo("CANCELLED");
        assertThat(statusOf(second)).isEqualTo("PENDING_PAYMENT");
        assertThat(jdbc.queryForMap("""
                select c.* from order_status_change c join orders o on o.id = c.order_id
                where o.order_number = ? order by c.id desc limit 1""", first))
                .containsEntry("from_status", "PENDING_PAYMENT")
                .containsEntry("to_status", "CANCELLED")
                .containsEntry("reason", "Replaced by a new order")
                .containsEntry("member_id", fan.id());
        assertThat(level(variant)).isEqualTo(new StockLevel(1, 1));
        assertThat(stockChangeCount("RELEASE")).isEqualTo(1);
    }

    @Test
    void 새_주문이_실패하면_이전_주문은_남는다() throws Exception {
        long variant = trainingVariant(5000, 1);
        add(fan, variant, 1);
        String first = orderNumber(order(fan, "key-1", 5000 + UK_FEE, false));
        add(fan, trainingVariant(1000, 0), 1);

        order(fan, "key-2", 6000 + UK_FEE, false).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OUT_OF_STOCK"));

        assertThat(statusOf(first)).isEqualTo("PENDING_PAYMENT");
        assertThat(orderCount()).isEqualTo(1);
        assertThat(level(variant)).isEqualTo(new StockLevel(1, 1));
        assertThat(stockChangeCount("RELEASE")).isZero();
    }

    @Test
    void 여러_회원이_동시에_다시_주문해도_교착되지_않는다() throws Exception {
        long a = trainingVariant(5000, 20);
        long b = trainingVariant(5000, 20);
        List<Customer> customers = customers(20);
        for (int i = 0; i < customers.size(); i++) {
            Customer customer = customers.get(i);
            long item = add(customer, i % 2 == 0 ? a : b, 1);
            order(customer, "key-1", 5000 + UK_FEE, false).andExpect(status().isCreated());
            cartService.delete(customer.id(), item);
            add(customer, i % 2 == 0 ? b : a, 1);
        }

        List<MockHttpServletResponse> responses = Concurrently.send(20,
                number -> order(customers.get(number), "key-2", 5000 + UK_FEE, false));

        assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsOnly(201);
        assertThat(level(a)).isEqualTo(new StockLevel(20, 10));
        assertThat(level(b)).isEqualTo(new StockLevel(20, 10));
        assertThat(jdbc.queryForObject("select count(*) from orders where status = 'PENDING_PAYMENT'", Integer.class))
                .isEqualTo(20);
    }

    @Test
    void 로그인해야_주문할_수_있다() throws Exception {
        for (MockHttpServletRequestBuilder request : List.of(get("/api/checkout"), post("/api/orders"))) {
            mvc.perform(request.with(csrfCookie())).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("LOGIN_REQUIRED"));
        }
    }

    /** 영국 배송지가 하나 있는 회원. 비밀번호 해시를 계산하지 않도록 로그인은 거치지 않는다. */
    private record Customer(long id, long addressId) {

        private RequestPostProcessor login() {
            return authentication(UsernamePasswordAuthenticationToken.authenticated(
                    new LoginMember(id, Role.CUSTOMER), null, AuthorityUtils.createAuthorityList("ROLE_CUSTOMER")));
        }
    }

    private Customer customer(String name) {
        long id = members.save(new Member(name + "@example.com", "unused", name, Role.CUSTOMER)).getId();
        return new Customer(id, address(id, "GB"));
    }

    private List<Customer> customers(int count) {
        List<Customer> customers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            customers.add(customer("fan-" + UUID.randomUUID()));
        }
        return customers;
    }

    private long address(long memberId, String countryCode) {
        return addressService.add(memberId, new AddressDetails("Alex Smith", "+44 20 7946 0958", countryCode,
                "1 Goodison Road", null, "Liverpool", null, "L4 4EL")).id();
    }

    private long kitProduct() {
        return testCatalog.onSale(kit(8000, null, 1500), Size.M);
    }

    private long badge(long productId) {
        long badge = badgeService.add("Premier League Player", 700).getId();
        productAdminService.changeBadges(productId, Set.of(badge));
        return badge;
    }

    private long trainingVariant(int price, int onHand) {
        long variant = testCatalog.variantId(testCatalog.onSale(training(price), Size.M), Size.M);
        if (onHand > 0) {
            receive(variant, onHand);
        }
        return variant;
    }

    private void receive(long variantId, int quantity) {
        inventory.receive(variantId, quantity, "입고", null);
    }

    /** @return 장바구니에 마지막으로 담긴 항목의 ID */
    private long add(Customer customer, long variantId, int quantity) {
        return cartService.add(customer.id(), variantId, null, null, quantity).lines().getLast().line().id();
    }

    private ResultActions checkout(Customer customer, long addressId) throws Exception {
        return perform(customer, get("/api/checkout").param("addressId", String.valueOf(addressId)));
    }

    private ResultActions order(Customer customer, String key, int expectedTotal, boolean agreed) throws Exception {
        return send(customer, post("/api/orders").header("Idempotency-Key", key),
                body(customer.addressId(), expectedTotal, agreed));
    }

    private static String body(long addressId, int expectedTotal, boolean agreed) {
        return """
                {"addressId": %d, "expectedTotal": %d, "customisationAgreed": %s}
                """.formatted(addressId, expectedTotal, agreed);
    }

    private ResultActions send(Customer customer, MockHttpServletRequestBuilder request, String body)
            throws Exception {
        return perform(customer, request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions perform(Customer customer, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(csrfCookie()).with(customer.login()));
    }

    private static void expectInvalidInput(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    private static void expectAgreementRequired(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CUSTOMISATION_AGREEMENT_REQUIRED"));
    }

    private static String orderNumber(ResultActions result) throws Exception {
        return JsonPath.read(result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.orderNumber");
    }

    private StockLevel level(long variantId) {
        return inventory.levels(List.of(variantId)).get(variantId);
    }

    private int orderCount() {
        return jdbc.queryForObject("select count(*) from orders", Integer.class);
    }

    private int stockChangeCount(String type) {
        return jdbc.queryForObject("select count(*) from stock_change where type = ?", Integer.class, type);
    }

    private String statusOf(String orderNumber) {
        return jdbc.queryForObject("select status from orders where order_number = ?", String.class, orderNumber);
    }

    private Instant agreedAt(Customer customer) {
        return jdbc.queryForObject("select customisation_agreed_at from orders where member_id = ?",
                (row, number) -> row.getTimestamp(1) == null ? null : row.getTimestamp(1).toInstant(), customer.id());
    }
}
