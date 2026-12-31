package com.notrevefc.store.order;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static com.notrevefc.store.TestCatalog.kit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestPaymentGateway;
import com.notrevefc.store.cart.application.CartService;
import com.notrevefc.store.catalog.MarkingChoice;
import com.notrevefc.store.catalog.application.BadgeService;
import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.application.AddressService;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import com.notrevefc.store.order.application.OrderFulfillmentService;
import com.notrevefc.store.order.application.OrderPaymentService;
import com.notrevefc.store.order.application.OrderService;
import com.notrevefc.store.order.application.OrderService.NewOrder;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class OrderFulfillmentTest {

    private static final LoginMember ADMIN = new LoginMember(77L, Role.ADMIN);
    private static final int UK_FEE = 495;
    private static final int PRICE = 8000;
    private static final int MARKING_PRICE = 1500;
    private static final int BADGE_PRICE = 700;
    private static final MarkingChoice MARKING = new MarkingChoice(null, "PICKFORD", 1);
    private static final List<String> ACTIONS = List.of("prepare", "start-marking", "ship", "deliver");
    private static final String SHIPMENT = """
            {"carrier": "Royal Mail", "trackingNumber": "AB123456789GB"}
            """;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestCatalog testCatalog;

    @Autowired
    TestPaymentGateway gateway;

    @Autowired
    MemberRepository members;

    @Autowired
    AddressService addressService;

    @Autowired
    ProductAdminService productAdminService;

    @Autowired
    BadgeService badgeService;

    @Autowired
    CartService cartService;

    @Autowired
    Inventory inventory;

    @Autowired
    OrderService orderService;

    @Autowired
    OrderPaymentService orderPaymentService;

    @Autowired
    OrderFulfillmentService orderFulfillmentService;

    @Autowired
    TransactionTemplate transaction;

    private long fanId;
    private long addressId;
    private long variant;
    private long badge;
    private int orderCount;

    @BeforeEach
    void 비우고_상품과_고객을_만든다() {
        StoreTables.clear(jdbc);
        jdbc.update("delete from member");
        gateway.reset();
        fanId = members.save(new Member("fan@example.com", "unused", "fan", Role.CUSTOMER)).getId();
        addressId = addressService.add(fanId, new AddressDetails("Alex Smith", "+44 20 7946 0958", "GB",
                "1 Goodison Road", null, "Liverpool", null, "L4 4EL")).id();
        long product = testCatalog.onSale(kit(PRICE, null, MARKING_PRICE), Size.M);
        badge = badgeService.add("Reimerp League Player", BADGE_PRICE).getId();
        productAdminService.changeBadges(product, Set.of(badge));
        variant = testCatalog.variantId(product, Size.M);
        inventory.receive(variant, 100, "입고", null);
    }

    /** 다른 테스트가 회원을 지울 수 있도록 배송지를 남기지 않는다. */
    @AfterEach
    void 배송지를_비운다() {
        jdbc.update("update member set default_address_id = null");
        jdbc.update("delete from member_address");
    }

    @Test
    void 마킹이_없는_주문을_배송_완료까지_처리한다() throws Exception {
        Order order = paidOrder(null, null);

        act(order, "prepare").andExpect(status().isNoContent());
        detail(order).andExpect(jsonPath("$.status").value("PREPARING"))
                .andExpect(jsonPath("$.shipment").value(nullValue()));

        act(order, "ship", """
                {"carrier": " Royal Mail ", "trackingNumber": " AB123456789GB "}
                """).andExpect(status().isNoContent());
        detail(order).andExpect(jsonPath("$.status").value("SHIPPED"))
                .andExpect(jsonPath("$.shipment.carrier").value("Royal Mail"))
                .andExpect(jsonPath("$.shipment.trackingNumber").value("AB123456789GB"))
                .andExpect(jsonPath("$.shipment.shippedAt").isNotEmpty())
                .andExpect(jsonPath("$.shipment.deliveredAt").value(nullValue()));

        act(order, "deliver").andExpect(status().isNoContent());
        detail(order).andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.shipment.trackingNumber").value("AB123456789GB"))
                .andExpect(jsonPath("$.shipment.deliveredAt").isNotEmpty())
                .andExpect(jsonPath("$.statusChanges[3:].from").value(contains("PAID", "PREPARING", "SHIPPED")))
                .andExpect(jsonPath("$.statusChanges[3:].to").value(contains("PREPARING", "SHIPPED", "DELIVERED")))
                .andExpect(jsonPath("$.statusChanges[3:].reason").value(contains("Preparing", "Shipped", "Delivered")))
                .andExpect(jsonPath("$.statusChanges[3:].memberId").value(contains(77, 77, 77)));
        mvc.perform(get("/api/orders/{orderNumber}", order.getOrderNumber())
                        .with(authentication(login(new LoginMember(fanId, Role.CUSTOMER)))))
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.shipment").doesNotExist());
    }

    @Test
    void 마킹_주문은_마킹_제작을_거쳐_발송한다() throws Exception {
        for (Order order : List.of(paidOrder(MARKING, null), paidOrder(null, badge))) {
            act(order, "prepare").andExpect(status().isNoContent());
            expectRejected(act(order, "ship"));
            assertThat(statusOf(order)).isEqualTo("PREPARING");

            act(order, "start-marking").andExpect(status().isNoContent());
            assertThat(statusOf(order)).isEqualTo("MARKING");
            act(order, "ship").andExpect(status().isNoContent());
            assertThat(statusOf(order)).isEqualTo("SHIPPED");
            detail(order).andExpect(jsonPath("$.statusChanges[4].reason").value("Customising"));
        }
    }

    @Test
    void 마킹이_없는_주문은_마킹_제작을_할_수_없다() throws Exception {
        Order order = paidOrder(null, null);
        act(order, "prepare").andExpect(status().isNoContent());

        expectRejected(act(order, "start-marking"));

        assertThat(statusOf(order)).isEqualTo("PREPARING");
    }

    @Test
    void 허용되지_않은_상태에서는_거절한다() throws Exception {
        Map<OrderStatus, String> allowed = Map.of(OrderStatus.PAID, "prepare", OrderStatus.PREPARING,
                "start-marking", OrderStatus.MARKING, "ship", OrderStatus.SHIPPED, "deliver");
        Order order = paidOrder(MARKING, null);

        for (OrderStatus status : OrderStatus.values()) {
            for (String action : ACTIONS) {
                jdbc.update("delete from shipment");
                jdbc.update("update orders set status = ? where id = ?", status.name(), order.getId());
                if (status == OrderStatus.SHIPPED) {
                    jdbc.update("""
                            insert into shipment (order_id, carrier, tracking_number, shipped_at)
                            values (?, 'Royal Mail', 'AB1', utc_timestamp(6))
                            """, order.getId());
                }
                int changes = count("order_status_change");
                int shipments = count("shipment");

                ResultActions result = act(order, action);

                if (action.equals(allowed.get(status))) {
                    result.andExpect(status().isNoContent());
                } else {
                    expectRejected(result);
                    assertThat(statusOf(order)).isEqualTo(status.name());
                    assertThat(count("order_status_change")).isEqualTo(changes);
                    assertThat(count("shipment")).isEqualTo(shipments);
                }
            }
        }
    }

    @Test
    void 발송을_연달아_눌러도_한_번만_처리한다() throws Exception {
        Order order = paidOrder(null, null);
        act(order, "prepare").andExpect(status().isNoContent());

        List<Integer> results = Concurrently.send(10, () -> act(order, "ship"));

        assertThat(results).containsOnly(204, 409);
        assertThat(Collections.frequency(results, 204)).isEqualTo(1);
        assertThat(count("shipment")).isEqualTo(1);
    }

    /** 발송이 커밋되기 전에 시작한 배송 완료도 그 뒤에는 저장된 송장을 찾아야 한다. */
    @Test
    void 발송이_끝나기를_기다린_배송_완료도_처리한다() throws Exception {
        Order order = paidOrder(null, null);
        orderFulfillmentService.prepare(ADMIN.id(), order.getOrderNumber());

        CompletableFuture<Void> delivery = transaction.execute(status -> {
            orderFulfillmentService.ship(ADMIN.id(), order.getOrderNumber(), "Royal Mail", "AB1");
            CompletableFuture<Void> waiting = CompletableFuture.runAsync(
                    () -> orderFulfillmentService.deliver(ADMIN.id(), order.getOrderNumber()));
            // 주문 잠금을 기다리는 동안에는 끝나지 않는다.
            assertThat(waiting).failsWithin(500, TimeUnit.MILLISECONDS);
            return waiting;
        });

        assertThat(delivery).succeedsWithin(10, TimeUnit.SECONDS);
        assertThat(statusOf(order)).isEqualTo("DELIVERED");
    }

    @Test
    void 송장을_잘못_입력하면_거절한다() throws Exception {
        Order order = paidOrder(null, null);
        act(order, "prepare").andExpect(status().isNoContent());

        for (String body : List.of("{}", shipment(" ", "AB1"), shipment("a".repeat(51), "AB1"),
                shipment("Royal Mail", " "), shipment("Royal Mail", "12 34"), shipment("Royal Mail", "한글"),
                shipment("Royal Mail", "1".repeat(51)))) {
            act(order, "ship", body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }

        assertThat(statusOf(order)).isEqualTo("PREPARING");
        act(order, "ship", shipment("a".repeat(50), "1".repeat(50))).andExpect(status().isNoContent());
    }

    @Test
    void 배송_중인_주문에_다시_결제해도_새로_결제하지_않는다() throws Exception {
        Order order = paidOrder(null, null);

        for (String status : List.of("PREPARING", "MARKING", "SHIPPED", "DELIVERED")) {
            jdbc.update("update orders set status = ? where id = ?", status, order.getId());
            assertThat(orderPaymentService.pay(fanId, order.getOrderNumber(), "tok_approve").getStatus())
                    .hasToString(status);
        }

        assertThat(gateway.approvals()).hasSize(1);
    }

    @Test
    void 고객은_주문_상태를_바꿀_수_없다() throws Exception {
        Order order = paidOrder(null, null);

        for (String action : ACTIONS) {
            act(new LoginMember(fanId, Role.CUSTOMER), order.getOrderNumber(), action, SHIPMENT)
                    .andExpect(status().isForbidden());
            act(ADMIN, "261230-AAAAAAAA", action, SHIPMENT).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        }

        assertThat(statusOf(order)).isEqualTo("PAID");
    }

    /** 유니폼 한 벌을 주문하고 결제한다. */
    private Order paidOrder(MarkingChoice marking, Long badgeId) {
        cartService.add(fanId, variant, marking, badgeId, 1);
        int total = PRICE + (marking == null ? 0 : MARKING_PRICE) + (badgeId == null ? 0 : BADGE_PRICE) + UK_FEE;
        Order order = orderService.create(fanId, "key-" + ++orderCount, new NewOrder(addressId, total, true)).order();
        orderPaymentService.pay(fanId, order.getOrderNumber(), "tok_approve");
        assertThat(statusOf(order)).isEqualTo("PAID");
        return order;
    }

    private ResultActions act(Order order, String action) throws Exception {
        return act(order, action, SHIPMENT);
    }

    private ResultActions act(Order order, String action, String body) throws Exception {
        return act(ADMIN, order.getOrderNumber(), action, body);
    }

    private ResultActions act(LoginMember loginMember, String orderNumber, String action, String body)
            throws Exception {
        return mvc.perform(post("/api/admin/orders/{orderNumber}/{action}", orderNumber, action).with(csrfCookie())
                .with(authentication(login(loginMember)))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions detail(Order order) throws Exception {
        return mvc.perform(get("/api/admin/orders/{orderNumber}", order.getOrderNumber())
                .with(authentication(login(ADMIN)))).andExpect(status().isOk());
    }

    private static UsernamePasswordAuthenticationToken login(LoginMember loginMember) {
        return UsernamePasswordAuthenticationToken.authenticated(loginMember, null,
                AuthorityUtils.createAuthorityList("ROLE_" + loginMember.role().name()));
    }

    private static String shipment(String carrier, String trackingNumber) {
        return """
                {"carrier": "%s", "trackingNumber": "%s"}
                """.formatted(carrier, trackingNumber);
    }

    private static void expectRejected(ResultActions result) throws Exception {
        result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ORDER_STATUS_NOT_CHANGEABLE"));
    }

    private String statusOf(Order order) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, order.getId());
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
