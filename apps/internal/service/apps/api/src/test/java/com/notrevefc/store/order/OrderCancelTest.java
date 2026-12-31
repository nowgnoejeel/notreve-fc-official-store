package com.notrevefc.store.order;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static com.notrevefc.store.TestCatalog.kit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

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
import com.notrevefc.store.inventory.StockLevel;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.application.AddressService;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import com.notrevefc.store.order.application.OrderExpirationJob;
import com.notrevefc.store.order.application.OrderFulfillmentService;
import com.notrevefc.store.order.application.OrderPaymentService;
import com.notrevefc.store.order.application.OrderService;
import com.notrevefc.store.order.application.OrderService.NewOrder;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.payment.application.PaymentService;
import com.notrevefc.store.payment.application.RefundJob;
import com.notrevefc.store.payment.gateway.GatewayResult;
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

@IntegrationTest
class OrderCancelTest {

    private static final LoginMember ADMIN = new LoginMember(77L, Role.ADMIN);
    private static final int UK_FEE = 495;
    private static final int PRICE = 8000;
    private static final int MARKING_PRICE = 1500;
    private static final int BADGE_PRICE = 700;
    private static final MarkingChoice MARKING = new MarkingChoice(null, "PICKFORD", 1);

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
    OrderExpirationJob expirationJob;

    @Autowired
    PaymentService paymentService;

    @Autowired
    RefundJob refundJob;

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
        badge = badgeService.add("Premier League Player", BADGE_PRICE).getId();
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
    void 결제한_주문을_고객이_취소한다() throws Exception {
        Order paid = paidOrder(line(null, null, 2));
        Order preparing = paidOrder(line(null, null, 1));
        prepare(preparing);
        assertThat(level()).isEqualTo(new StockLevel(97, 0));

        for (Order order : List.of(paid, preparing)) {
            cancel(order).andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderNumber").value(order.getOrderNumber()))
                    .andExpect(jsonPath("$.status").value("CANCELLED"));
            assertThat(lastStatusChange(order)).containsEntry("to_status", "CANCELLED")
                    .containsEntry("reason", "Cancelled by customer").containsEntry("member_id", fanId);
            assertThat(refundOf(order)).containsEntry("status", "PENDING")
                    .containsEntry("reason", "Cancelled by customer")
                    .containsEntry("amount", order.getTotalAmount());
        }

        assertThat(level()).isEqualTo(new StockLevel(100, 0));
        assertThat(jdbc.queryForMap("select * from stock_change where type = 'RESTOCK' and order_id = ?",
                paid.getId())).containsEntry("quantity", 2).containsEntry("on_hand_after", 99)
                .containsEntry("reserved_after", 0).containsEntry("reason", "Cancelled by customer")
                .containsEntry("admin_id", null);
        refundJob.run();
        assertThat(refundOf(paid)).containsEntry("status", "COMPLETED");
        assertThat(gateway.refunds()).extracting(TestPaymentGateway.RefundRequest::amount)
                .containsExactlyInAnyOrder(2 * PRICE + UK_FEE, PRICE + UK_FEE);
    }

    @Test
    void 마킹_주문은_결제_후_고객이_취소할_수_없다() throws Exception {
        for (Order order : List.of(paidOrder(line(MARKING, null, 1)), paidOrder(line(null, badge, 1)),
                paidOrder(line(MARKING, null, 1), line(null, null, 1)))) {
            for (String status : List.of("PAID", "PREPARING", "MARKING")) {
                changeStatus(order, status);
                cancel(order).andExpect(status().isConflict())
                        .andExpect(jsonPath("$.code").value("CUSTOMISED_ORDER_NOT_CANCELLABLE"));
                assertThat(statusOf(order)).isEqualTo(status);
            }
        }

        assertThat(count("payment_refund")).isZero();
        assertThat(restockCount()).isZero();
    }

    @Test
    void 발송한_주문은_취소할_수_없다() throws Exception {
        for (Order order : List.of(paidOrder(line(null, null, 1)), paidOrder(line(MARKING, null, 1)))) {
            for (String status : List.of("SHIPPED", "DELIVERED")) {
                changeStatus(order, status);
                expectNotCancellable(cancel(order));
                expectNotCancellable(cancelByAdmin(order, "상품 파손", true));
                assertThat(statusOf(order)).isEqualTo(status);
            }
        }

        assertThat(count("payment_refund")).isZero();
        assertThat(restockCount()).isZero();
    }

    @Test
    void 관리자가_사유를_적고_취소한다() throws Exception {
        for (String status : List.of("PAID", "PREPARING", "MARKING")) {
            Order order = paidOrder(line(MARKING, null, 1));
            changeStatus(order, status);

            cancelByAdmin(order, " 상품 파손 ", true).andExpect(status().isNoContent());

            assertThat(statusOf(order)).isEqualTo("CANCELLED");
            assertThat(lastStatusChange(order)).containsEntry("from_status", status)
                    .containsEntry("reason", "상품 파손").containsEntry("member_id", ADMIN.id());
            assertThat(refundOf(order)).containsEntry("status", "PENDING").containsEntry("reason", "상품 파손")
                    .containsEntry("amount", order.getTotalAmount());
        }
    }

    /** 같은 옵션이라도 이미 마킹했을 수 있는 수량은 다시 팔 수 없다. */
    @Test
    void 마킹_제작_중에는_마킹한_상품을_복구하지_않는다() throws Exception {
        Order mixed = paidOrder(line(MARKING, null, 2), line(null, null, 1));
        changeStatus(mixed, "MARKING");
        cancelByAdmin(mixed, "제작 불가", true).andExpect(status().isNoContent());
        assertThat(level()).isEqualTo(new StockLevel(98, 0));

        Order customised = paidOrder(line(MARKING, null, 1), line(null, badge, 1));
        changeStatus(customised, "MARKING");
        cancelByAdmin(customised, "제작 불가", true).andExpect(status().isNoContent());
        assertThat(level()).isEqualTo(new StockLevel(96, 0));
        assertThat(restockCount()).isEqualTo(1);

        Order preparing = paidOrder(line(MARKING, null, 2), line(null, null, 1));
        prepare(preparing);
        cancelByAdmin(preparing, "제작 불가", true).andExpect(status().isNoContent());
        assertThat(level()).isEqualTo(new StockLevel(96, 0));
    }

    @Test
    void 복구하지_않기로_하면_재고가_그대로다() throws Exception {
        Order order = paidOrder(line(null, null, 2));

        cancelByAdmin(order, "상품 파손", false).andExpect(status().isNoContent());

        assertThat(statusOf(order)).isEqualTo("CANCELLED");
        assertThat(level()).isEqualTo(new StockLevel(98, 0));
        assertThat(restockCount()).isZero();
        assertThat(refundOf(order)).containsEntry("status", "PENDING");
    }

    @Test
    void 관리자도_결제가_끝나지_않은_주문은_취소할_수_없다() throws Exception {
        Order order = order(line(null, null, 1));
        expectNotCancellable(cancelByAdmin(order, "상품 파손", true));
        assertThat(statusOf(order)).isEqualTo("PENDING_PAYMENT");

        gateway.onApprove(approval -> new GatewayResult.Unknown());
        orderPaymentService.pay(fanId, order.getOrderNumber(), "tok_approve");
        expectNotCancellable(cancelByAdmin(order, "상품 파손", true));
        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");
        assertThat(level()).isEqualTo(new StockLevel(100, 1));

        // 결제되지 않은 주문의 상품은 장바구니에 남아 있다.
        jdbc.update("delete from cart_item");
        Order expired = order(line(null, null, 1));
        jdbc.update("update orders set expires_at = created_at - interval 1 second where id = ?", expired.getId());
        expirationJob.run();
        expectNotCancellable(cancelByAdmin(expired, "상품 파손", true));
        assertThat(statusOf(expired)).isEqualTo("EXPIRED");
        assertThat(count("payment_refund")).isZero();
    }

    @Test
    void 취소_요청이_잘못되면_거절한다() throws Exception {
        Order order = paidOrder(line(null, null, 1));

        for (String body : List.of("{}", "{\"reason\": \" \", \"restock\": true}", "{\"reason\": \"파손\"}",
                "{\"reason\": \"%s\", \"restock\": true}".formatted("가".repeat(201)))) {
            cancelByAdmin(ADMIN, order.getOrderNumber(), body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }
        String valid = "{\"reason\": \"파손\", \"restock\": true}";
        cancelByAdmin(new LoginMember(fanId, Role.CUSTOMER), order.getOrderNumber(), valid)
                .andExpect(status().isForbidden());
        for (ResultActions result : List.of(cancelByAdmin(ADMIN, "261230-AAAAAAAA", valid),
                cancel(new LoginMember(fanId + 1, Role.CUSTOMER), order))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        }

        assertThat(statusOf(order)).isEqualTo("PAID");
        cancelByAdmin(order, "가".repeat(200), true).andExpect(status().isNoContent());
    }

    @Test
    void 취소와_발송이_겹치면_한쪽만_성공한다() throws Exception {
        for (int i = 0; i < 20; i++) {
            Order order = paidOrder(line(null, null, 1));
            prepare(order);
            int onHand = level().onHand();
            AtomicInteger turn = new AtomicInteger();

            List<Integer> results = Concurrently.send(2, () -> turn.getAndIncrement() == 0
                    ? cancel(order)
                    : perform(ADMIN, "/api/admin/orders/" + order.getOrderNumber() + "/ship",
                            "{\"carrier\": \"Royal Mail\", \"trackingNumber\": \"AB1\"}"));

            assertThat(results).containsOnlyOnce(409);
            boolean cancelled = results.contains(200);
            assertThat(statusOf(order)).isEqualTo(cancelled ? "CANCELLED" : "SHIPPED");
            assertThat(countOf("payment_refund r join payment p on p.id = r.payment_id", order))
                    .isEqualTo(cancelled ? 1 : 0);
            assertThat(countOf("shipment", order)).isEqualTo(cancelled ? 0 : 1);
            assertThat(level().onHand()).isEqualTo(cancelled ? onHand + 1 : onHand);
        }
    }

    @Test
    void 연달아_취소해도_한_번만_환불하고_복구한다() throws Exception {
        Order order = paidOrder(line(null, null, 2));

        List<Integer> results = Concurrently.send(10, () -> cancel(order));

        assertThat(results).containsOnly(200, 409);
        assertThat(Collections.frequency(results, 200)).isEqualTo(1);
        assertThat(count("payment_refund")).isEqualTo(1);
        assertThat(restockCount()).isEqualTo(1);
        assertThat(level()).isEqualTo(new StockLevel(100, 0));
    }

    /** 알림은 결제를 먼저 잠그고, 취소는 주문을 먼저 잠근다. */
    @Test
    void 취소와_중복_결제_알림이_겹쳐도_교착되지_않는다() throws Exception {
        for (int i = 0; i < 20; i++) {
            Order order = paidOrder(line(null, null, 1));
            String reference = jdbc.queryForObject("select reference from payment where order_id = ?", String.class,
                    order.getId());
            AtomicInteger turn = new AtomicInteger();

            List<Integer> results = Concurrently.call(4, () -> {
                if (turn.getAndIncrement() == 0) {
                    return cancel(order).andReturn().getResponse().getStatus();
                }
                paymentService.applyNotification(reference, new GatewayResult.Approved(order.getTotalAmount()));
                return 0;
            });

            assertThat(results).contains(200);
            assertThat(statusOf(order)).isEqualTo("CANCELLED");
            assertThat(level()).isEqualTo(new StockLevel(100, 0));
        }
    }

    @Test
    void 환불에_실패해도_취소는_유지된다() throws Exception {
        Order order = paidOrder(line(null, null, 1));
        gateway.onRefund(request -> false);

        cancel(order).andExpect(status().isOk());
        for (int i = 0; i < 5; i++) {
            refundJob.run();
            jdbc.update("update payment_refund set next_attempt_at = created_at where next_attempt_at is not null");
        }

        assertThat(statusOf(order)).isEqualTo("CANCELLED");
        assertThat(refundOf(order)).containsEntry("status", "FAILED");
        assertThat(jdbc.queryForObject("select type from payment_review where resolved_at is null", String.class))
                .isEqualTo("REFUND_FAILED");
    }

    private record Line(MarkingChoice marking, Long badgeId, int quantity) {

        private int amount() {
            return (PRICE + (marking == null ? 0 : MARKING_PRICE) + (badgeId == null ? 0 : BADGE_PRICE)) * quantity;
        }
    }

    private static Line line(MarkingChoice marking, Long badgeId, int quantity) {
        return new Line(marking, badgeId, quantity);
    }

    /** 모든 항목은 같은 옵션이다. */
    private Order order(Line... lines) {
        int total = UK_FEE;
        for (Line line : lines) {
            cartService.add(fanId, variant, line.marking(), line.badgeId(), line.quantity());
            total += line.amount();
        }
        return orderService.create(fanId, "key-" + ++orderCount, new NewOrder(addressId, total, true)).order();
    }

    private Order paidOrder(Line... lines) {
        Order order = order(lines);
        orderPaymentService.pay(fanId, order.getOrderNumber(), "tok_approve");
        assertThat(statusOf(order)).isEqualTo("PAID");
        return order;
    }

    private void prepare(Order order) {
        orderFulfillmentService.prepare(ADMIN.id(), order.getOrderNumber());
    }

    /** 거쳐야 하는 상태를 건너뛰고 바로 바꾼다. */
    private void changeStatus(Order order, String status) {
        jdbc.update("update orders set status = ? where id = ?", status, order.getId());
    }

    private ResultActions cancel(Order order) throws Exception {
        return cancel(new LoginMember(fanId, Role.CUSTOMER), order);
    }

    private ResultActions cancel(LoginMember loginMember, Order order) throws Exception {
        return perform(loginMember, "/api/orders/" + order.getOrderNumber() + "/cancel", "");
    }

    private ResultActions cancelByAdmin(Order order, String reason, boolean restock) throws Exception {
        return cancelByAdmin(ADMIN, order.getOrderNumber(),
                "{\"reason\": \"%s\", \"restock\": %s}".formatted(reason, restock));
    }

    private ResultActions cancelByAdmin(LoginMember loginMember, String orderNumber, String body) throws Exception {
        return perform(loginMember, "/api/admin/orders/" + orderNumber + "/cancel", body);
    }

    private ResultActions perform(LoginMember loginMember, String url, String body) throws Exception {
        return mvc.perform(post(url).with(csrfCookie()).with(authentication(login(loginMember)))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static void expectNotCancellable(ResultActions result) throws Exception {
        result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ORDER_NOT_CANCELLABLE"));
    }

    private Map<String, Object> refundOf(Order order) {
        return jdbc.queryForMap("""
                select r.* from payment_refund r join payment p on p.id = r.payment_id where p.order_id = ?
                """, order.getId());
    }

    private Map<String, Object> lastStatusChange(Order order) {
        return jdbc.queryForMap("select * from order_status_change where order_id = ? order by id desc limit 1",
                order.getId());
    }

    private StockLevel level() {
        return inventory.levels(List.of(variant)).get(variant);
    }

    private int restockCount() {
        return jdbc.queryForObject("select count(*) from stock_change where type = 'RESTOCK'", Integer.class);
    }

    private int countOf(String table, Order order) {
        return jdbc.queryForObject("select count(*) from " + table + " where order_id = ?", Integer.class,
                order.getId());
    }

    private static UsernamePasswordAuthenticationToken login(LoginMember loginMember) {
        return UsernamePasswordAuthenticationToken.authenticated(loginMember, null,
                AuthorityUtils.createAuthorityList("ROLE_" + loginMember.role().name()));
    }

    private String statusOf(Order order) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, order.getId());
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
