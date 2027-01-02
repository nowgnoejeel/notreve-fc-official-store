package com.notrevefc.store.payment;

import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestPaymentGateway;
import com.notrevefc.store.cart.application.CartService;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.inventory.StockLevel;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.application.AddressService;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import com.notrevefc.store.order.application.OrderPaymentService;
import com.notrevefc.store.order.application.OrderService;
import com.notrevefc.store.order.application.OrderService.NewOrder;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderStatus;
import com.notrevefc.store.payment.application.PaymentCheckJob;
import com.notrevefc.store.payment.gateway.GatewayResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 결제 응답을 받지 못했을 때 알림과 조회로 결과를 확정하는지 확인한다. */
@IntegrationTest
class PaymentResultTest {

    private static final int UK_FEE = 495;
    private static final int PRICE = 5000;
    private static final int AMOUNT = PRICE + UK_FEE;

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
    CartService cartService;

    @Autowired
    Inventory inventory;

    @Autowired
    OrderService orderService;

    @Autowired
    OrderPaymentService orderPaymentService;

    @Autowired
    PaymentCheckJob checkJob;

    private long variant;
    private int customers;

    @BeforeEach
    void 비우고_상품을_만든다() {
        StoreTables.clear(jdbc);
        jdbc.update("delete from member");
        gateway.reset();
        gateway.onApprove(approval -> new GatewayResult.Unknown());
        variant = stockedVariant();
    }

    /** 다른 테스트가 회원을 지울 수 있도록 배송지를 남기지 않는다. */
    @AfterEach
    void 배송지를_비운다() {
        jdbc.update("update member set default_address_id = null");
        jdbc.update("delete from member_address");
    }

    @Test
    void 서명을_검증한다() throws Exception {
        Order order = confirmingOrder();
        String body = notification(referenceOf(order), "APPROVED", AMOUNT);
        Instant now = Instant.now();

        for (String signature : new String[] {
                null,
                "",
                "broken",
                TestSignature.sign("other-secret", now, body),
                TestSignature.sign(IntegrationTest.NOTIFICATION_SECRET, now, body + " "),
                TestSignature.sign(IntegrationTest.NOTIFICATION_SECRET, now.minusSeconds(301), body)}) {
            send(body, signature).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_SIGNATURE"));
        }

        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");
        notify(order, "APPROVED").andExpect(status().isNoContent());
    }

    @Test
    void 알림으로_주문을_확정한다() throws Exception {
        Order approved = confirmingOrder();
        Order declined = confirmingOrder();
        assertThat(level()).isEqualTo(new StockLevel(5, 2));

        notify(approved, "APPROVED").andExpect(status().isNoContent());
        notify(declined, "DECLINED").andExpect(status().isNoContent());

        assertThat(statusOf(approved)).isEqualTo("PAID");
        assertThat(paymentStatusOf(approved)).isEqualTo("APPROVED");
        assertThat(statusOf(declined)).isEqualTo("PAYMENT_FAILED");
        assertThat(paymentStatusOf(declined)).isEqualTo("DECLINED");
        assertThat(level()).isEqualTo(new StockLevel(4, 0));
    }

    /** 결제사가 다시 보낼 필요가 없으므로 받았다고 답하고, 결과를 알 때까지 기다린다. */
    @Test
    void 결과가_아닌_알림은_무시한다() throws Exception {
        Order order = confirmingOrder();

        notify(order, "PROCESSING").andExpect(status().isNoContent());

        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");
    }

    @Test
    void 해석할_수_없는_알림은_400이다() throws Exception {
        String body = "{\"reference\": ";

        send(body, TestSignature.sign(IntegrationTest.NOTIFICATION_SECRET, Instant.now(), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 같은_알림이_여러_번_와도_한_번만_처리한다() throws Exception {
        Order order = confirmingOrder();

        assertThat(Concurrently.send(10, () -> notify(order, "APPROVED"))).containsOnly(204);
        notify(order, "APPROVED").andExpect(status().isNoContent());

        assertThat(statusOf(order)).isEqualTo("PAID");
        assertThat(stockChanges(order, "SALE")).isEqualTo(1);
        assertThat(level()).isEqualTo(new StockLevel(4, 0));
    }

    @Test
    void 알림이_응답보다_먼저_와도_한_번만_처리한다() {
        gateway.onApprove(approval -> {
            try {
                sendSigned(notification(approval.reference(), "APPROVED", approval.amount()))
                        .andExpect(status().isNoContent());
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
            return new GatewayResult.Approved(approval.amount());
        });

        Order order = pay(order(variant));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(stockChanges(order, "SALE")).isEqualTo(1);
        assertThat(level()).isEqualTo(new StockLevel(4, 0));
    }

    @Test
    void 모르는_결제의_알림은_404다() throws Exception {
        sendSigned(notification("3f0c9a52-6f0e-4b7e-9a43-0d3f8f1f2a11", "APPROVED", AMOUNT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAYMENT_NOT_FOUND"));
    }

    @Test
    void 응답이_유실돼도_조회해서_확정한다() {
        Order order = confirmingOrder();
        boolean[] inTransaction = {true};
        gateway.onFind(reference -> {
            inTransaction[0] = TransactionSynchronizationManager.isActualTransactionActive();
            return new GatewayResult.Approved(AMOUNT);
        });

        passSeconds(order, 10);
        checkJob.run();

        assertThat(gateway.finds()).containsExactly(referenceOf(order));
        assertThat(inTransaction[0]).isFalse();
        assertThat(statusOf(order)).isEqualTo("PAID");
        assertThat(level()).isEqualTo(new StockLevel(4, 0));

        checkJob.run();
        assertThat(gateway.finds()).hasSize(1);
    }

    @Test
    void 정한_간격으로_조회한다() {
        Order order = confirmingOrder();
        passSeconds(order, 9);
        checkJob.run();
        assertThat(gateway.finds()).isEmpty();

        // 요청하고 지난 시간과, 그때 조회한 뒤 다음에 조회할 시각(초)
        int[][] schedule = {{10, 20}, {25, 30}, {50, 60}, {59, 60}, {60, 120}, {130, 180}, {1740, 1800}};
        for (int i = 0; i < schedule.length; i++) {
            passSeconds(order, schedule[i][0]);
            checkJob.run();
            checkJob.run();

            assertThat(gateway.finds()).as("%d초 뒤", schedule[i][0]).hasSize(i + 1);
            assertThat(jdbc.queryForObject("""
                    select timestampdiff(microsecond, requested_at, next_check_at) from payment
                    """, Long.class)).as("%d초 뒤", schedule[i][0]).isEqualTo(schedule[i][1] * 1_000_000L);
        }
        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");
    }

    /** 결제 요청이 아직 결제사에 도착하지 않았을 수 있다. */
    @Test
    void 기록이_없으면_1분_뒤부터_실패로_본다() {
        Order order = confirmingOrder();
        gateway.onFind(reference -> new GatewayResult.NotFound());

        passSeconds(order, 50);
        checkJob.run();
        assertThat(gateway.finds()).hasSize(1);
        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");
        assertThat(level()).isEqualTo(new StockLevel(5, 1));

        passSeconds(order, 60);
        checkJob.run();
        assertThat(statusOf(order)).isEqualTo("PAYMENT_FAILED");
        assertThat(reasonOf(order, "PAYMENT_FAILED")).isEqualTo("No payment record");
        assertThat(paymentStatusOf(order)).isEqualTo("FAILED");
        assertThat(level()).isEqualTo(new StockLevel(5, 0));
    }

    @Test
    void 요청하고_30분이_지나면_만료시킨다() {
        Order order = confirmingOrder();

        passSeconds(order, 30 * 60 - 1);
        checkJob.run();
        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");
        assertThat(level()).isEqualTo(new StockLevel(5, 1));

        int finds = gateway.finds().size();
        passSeconds(order, 30 * 60);
        checkJob.run();
        assertThat(gateway.finds()).hasSize(finds);
        assertThat(paymentStatusOf(order)).isEqualTo("UNKNOWN");
        assertThat(jdbc.queryForObject("select resolved_at from payment", Object.class)).isNull();
        assertThat(statusOf(order)).isEqualTo("EXPIRED");
        assertThat(reasonOf(order, "EXPIRED")).isEqualTo("Payment result not confirmed in time");
        assertThat(level()).isEqualTo(new StockLevel(5, 0));
    }

    @Test
    void 주문_반영이_실패하면_결제도_되돌리고_다시_확정한다() {
        Order order = confirmingOrder();
        gateway.onFind(reference -> new GatewayResult.Approved(AMOUNT));
        jdbc.update("update stock set reserved = 0 where variant_id = ?", variant);

        passSeconds(order, 10);
        checkJob.run();
        assertThat(paymentStatusOf(order)).isEqualTo("REQUESTED");
        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");

        jdbc.update("update stock set reserved = 1 where variant_id = ?", variant);
        passSeconds(order, 20);
        checkJob.run();
        assertThat(paymentStatusOf(order)).isEqualTo("APPROVED");
        assertThat(statusOf(order)).isEqualTo("PAID");
        assertThat(level()).isEqualTo(new StockLevel(4, 0));
    }

    @Test
    void 한_건이_실패해도_나머지를_확정한다() {
        long brokenVariant = stockedVariant();
        Order broken = pay(order(brokenVariant));
        Order brokenAndOverdue = pay(order(brokenVariant));
        Order normal = confirmingOrder();
        Order overdue = confirmingOrder();
        gateway.onFind(reference -> new GatewayResult.Approved(AMOUNT));
        jdbc.update("update stock set reserved = 0 where variant_id = ?", brokenVariant);

        passSeconds(brokenAndOverdue, 31 * 60);
        passSeconds(overdue, 30 * 60);
        passSeconds(broken, 20);
        passSeconds(normal, 10);
        checkJob.run();

        assertThat(statusOf(broken)).isEqualTo("PAYMENT_CONFIRMING");
        assertThat(statusOf(brokenAndOverdue)).isEqualTo("PAYMENT_CONFIRMING");
        assertThat(statusOf(overdue)).isEqualTo("EXPIRED");
        assertThat(statusOf(normal)).isEqualTo("PAID");
    }

    @Test
    void 만료와_승인이_겹쳐도_재고가_맞는다() throws Exception {
        int rounds = 40;
        int expiredFirst = 0;
        inventory.receive(variant, rounds, "입고", null);

        for (int i = 1; i <= rounds; i++) {
            Order order = confirmingOrder();
            passSeconds(order, 30 * 60);
            // 승인과 만료 중 어느 쪽이 먼저인지 매번 달라지게 한다. 처음에는 만료가, 나중에는 승인이 앞선다.
            int approvalLead = (i - rounds / 2) * 3;
            AtomicInteger turn = new AtomicInteger();

            List<Integer> results = Concurrently.call(2, () -> {
                if (turn.getAndIncrement() == 0) {
                    Thread.sleep(Math.max(0, -approvalLead));
                    return notify(order, "APPROVED").andReturn().getResponse().getStatus();
                }
                Thread.sleep(Math.max(0, approvalLead));
                checkJob.run();
                return 0;
            });

            assertThat(results).containsExactlyInAnyOrder(204, 0);
            assertThat(paymentStatusOf(order) + " " + statusOf(order)).isEqualTo("APPROVED PAID");
            assertThat(stockChanges(order, "SALE")).isEqualTo(1);
            assertThat(stockChanges(order, "RELEASE")).isBetween(0, 1);
            assertThat(level()).isEqualTo(new StockLevel(5 + rounds - i, 0));
            expiredFirst += stockChanges(order, "RELEASE");
        }

        assertThat(expiredFirst).as("만료가 먼저 처리된 횟수").isBetween(1, rounds - 1);
    }

    @Test
    void 만료와_거절이_겹쳐도_재고가_맞는다() throws Exception {
        for (int i = 0; i < 20; i++) {
            Order order = confirmingOrder();
            passSeconds(order, 30 * 60);
            AtomicInteger turn = new AtomicInteger();

            List<Integer> results = Concurrently.call(2, () -> {
                if (turn.getAndIncrement() == 0) {
                    return notify(order, "DECLINED").andReturn().getResponse().getStatus();
                }
                checkJob.run();
                return 0;
            });

            assertThat(results).containsExactlyInAnyOrder(204, 0);
            assertThat(paymentStatusOf(order) + " " + statusOf(order))
                    .isIn("DECLINED PAYMENT_FAILED", "DECLINED EXPIRED");
            assertThat(stockChanges(order, "RELEASE")).isEqualTo(1);
            assertThat(level()).isEqualTo(new StockLevel(5, 0));
        }
    }

    private long stockedVariant() {
        long variantId = testCatalog.variantId(testCatalog.onSale(training(PRICE), Size.M), Size.M);
        inventory.receive(variantId, 5, "입고", null);
        return variantId;
    }

    /** 결제를 요청했지만 결과를 받지 못한 주문. */
    private Order confirmingOrder() {
        Order order = pay(order(variant));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_CONFIRMING);
        return order;
    }

    private Order pay(Order order) {
        return orderPaymentService.pay(order.getMemberId(), order.getOrderNumber(), "tok_approve");
    }

    /** 새 고객이 상품 하나를 주문한다. */
    private Order order(long variantId) {
        String name = "fan-" + customers++;
        long memberId = members.save(new Member(name + "@example.com", "unused", name, Role.CUSTOMER)).getId();
        long addressId = addressService.add(memberId, new AddressDetails("Alex Smith", "+44 20 7946 0958", "GB",
                "1 Goodison Road", null, "Liverpool", null, "L4 4EL")).id();
        cartService.add(memberId, variantId, null, null, 1);
        return orderService.create(memberId, "key-1", new NewOrder(addressId, AMOUNT, false)).order();
    }

    /** 결제를 요청하고 시간이 지난 것처럼 바꾼다. 조회할 시각도 지나 있게 한다. */
    private void passSeconds(Order order, int seconds) {
        jdbc.update("""
                update payment set requested_at = utc_timestamp(6) - interval ? second,
                    next_check_at = requested_at + interval 10 second
                where order_id = ?
                """, seconds, order.getId());
    }

    private ResultActions notify(Order order, String status) throws Exception {
        return sendSigned(notification(referenceOf(order), status, AMOUNT));
    }

    private ResultActions sendSigned(String body) throws Exception {
        return send(body, TestSignature.sign(IntegrationTest.NOTIFICATION_SECRET, Instant.now(), body));
    }

    /** 결제사는 로그인하지 않고 CSRF 토큰도 보내지 않는다. */
    private ResultActions send(String body, String signature) throws Exception {
        MockHttpServletRequestBuilder request = post("/api/payments/notifications")
                .contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(signature == null ? request : request.header("Fakepay-Signature", signature));
    }

    private static String notification(String reference, String status, int amount) {
        return """
                {"reference": "%s", "status": "%s", "amount": %d}""".formatted(reference, status, amount);
    }

    private String referenceOf(Order order) {
        return jdbc.queryForObject("select reference from payment where order_id = ?", String.class, order.getId());
    }

    private String paymentStatusOf(Order order) {
        return jdbc.queryForObject("select status from payment where order_id = ?", String.class, order.getId());
    }

    private String statusOf(Order order) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, order.getId());
    }

    private String reasonOf(Order order, String status) {
        return jdbc.queryForObject("select reason from order_status_change where order_id = ? and to_status = ?",
                String.class, order.getId(), status);
    }

    private int stockChanges(Order order, String type) {
        return jdbc.queryForObject("select count(*) from stock_change where order_id = ? and type = ?",
                Integer.class, order.getId(), type);
    }

    private StockLevel level() {
        return inventory.levels(List.of(variant)).get(variant);
    }
}
