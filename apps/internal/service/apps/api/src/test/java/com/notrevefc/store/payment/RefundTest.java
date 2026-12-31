package com.notrevefc.store.payment;

import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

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
import com.notrevefc.store.payment.application.PaymentService;
import com.notrevefc.store.payment.application.RefundJob;
import com.notrevefc.store.payment.gateway.GatewayResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 돌려줘야 할 돈을 빠짐없이, 한 번만 환불하는지 확인한다. */
@IntegrationTest
class RefundTest {

    private static final int UK_FEE = 495;
    private static final int PRICE = 5000;
    private static final int AMOUNT = PRICE + UK_FEE;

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
    PaymentService paymentService;

    @Autowired
    PaymentCheckJob checkJob;

    @Autowired
    Payments payments;

    @Autowired
    RefundJob refundJob;

    @Autowired
    TransactionTemplate transaction;

    private long variant;
    private int customers;

    @BeforeEach
    void 비우고_상품을_만든다() {
        StoreTables.clear(jdbc);
        jdbc.update("delete from member");
        gateway.reset();
        gateway.onApprove(approval -> new GatewayResult.Unknown());
        variant = testCatalog.variantId(testCatalog.onSale(training(PRICE), Size.M), Size.M);
        inventory.receive(variant, 5, "입고", null);
    }

    /** 다른 테스트가 회원을 지울 수 있도록 배송지를 남기지 않는다. */
    @AfterEach
    void 배송지를_비운다() {
        jdbc.update("update member set default_address_id = null");
        jdbc.update("delete from member_address");
    }

    @Test
    void 금액이_다르면_취소하고_환불한다() {
        for (int amount : new int[] {AMOUNT + 100, AMOUNT - 100}) {
            Order order = mismatchedOrder(amount);

            assertThat(statusOf(order)).isEqualTo("CANCELLED");
            assertThat(reasonOf(order, "CANCELLED")).isEqualTo("Approved amount mismatch");
            assertThat(level()).isEqualTo(new StockLevel(5, 0));
            assertThat(cartService.lines(order.getMemberId())).hasSize(1);
            assertThat(jdbc.queryForMap("select * from payment where order_id = ?", order.getId()))
                    .containsEntry("status", "APPROVED").containsEntry("approved_amount", amount)
                    .containsEntry("next_check_at", null);

            refundJob.run();
            assertThat(refundOf(order)).containsEntry("status", "COMPLETED").containsEntry("amount", amount)
                    .containsEntry("reason", "Approved amount mismatch").containsEntry("attempts", 1)
                    .containsEntry("next_attempt_at", null).doesNotContainEntry("completed_at", null);
            assertThat(gateway.refunds()).last().isEqualTo(new TestPaymentGateway.RefundRequest(referenceOf(order),
                    (String) refundOf(order).get("reference"), amount));
        }
        refundJob.run();
        assertThat(gateway.refunds()).hasSize(2);
    }

    /** 선점은 만료될 때 이미 풀렸으므로 다시 풀지 않는다. */
    @Test
    void 만료된_뒤에도_금액이_다르면_취소하고_환불한다() {
        Order order = confirmingOrder();
        jdbc.update("update payment set requested_at = requested_at - interval 30 minute");
        checkJob.run();
        assertThat(statusOf(order)).isEqualTo("EXPIRED");

        paymentService.applyNotification(referenceOf(order), new GatewayResult.Approved(AMOUNT + 100));

        assertThat(statusOf(order)).isEqualTo("CANCELLED");
        assertThat(level()).isEqualTo(new StockLevel(5, 0));
        assertThat(refundOf(order)).containsEntry("amount", AMOUNT + 100);
    }

    @Test
    void 이미_등록한_환불은_그대로_둔다() {
        Order order = mismatchedOrder(AMOUNT + 100);
        Map<String, Object> before = refundOf(order);

        transaction.executeWithoutResult(status -> payments.refund(order.getId(), "다른 사유"));

        assertThat(refundOf(order)).isEqualTo(before);
    }

    @Test
    void 승인되지_않은_결제는_환불할_수_없다() {
        Order order = confirmingOrder();

        assertThatThrownBy(() -> transaction.executeWithoutResult(
                status -> payments.refund(order.getId(), "사유"))).isInstanceOf(IllegalStateException.class);

        assertThat(jdbc.queryForObject("select count(*) from payment_refund", Integer.class)).isZero();
    }

    @Test
    void 환불에_실패하면_간격을_늘려_다시_시도한다() {
        gateway.onRefund(request -> false);
        Order order = mismatchedOrder(AMOUNT + 100);

        int[] delays = {60, 5 * 60, 30 * 60, 2 * 60 * 60};
        for (int i = 0; i < delays.length; i++) {
            Instant before = Instant.now();
            refundJob.run();
            refundJob.run();

            assertThat(gateway.refunds()).hasSize(i + 1);
            assertThat(refundOf(order)).containsEntry("status", "PENDING").containsEntry("attempts", i + 1);
            assertThat(nextAttemptAt()).isBetween(before.plusSeconds(delays[i]).minusMillis(1),
                    Instant.now().plusSeconds(delays[i]));
            passAttemptTime();
        }

        refundJob.run();
        assertThat(refundOf(order)).containsEntry("status", "FAILED").containsEntry("attempts", 5)
                .containsEntry("next_attempt_at", null).containsEntry("completed_at", null);
        refundJob.run();
        assertThat(gateway.refunds()).hasSize(5);
    }

    /** 마지막 시도 중에 서버가 꺼지면 결과를 저장하지 못한다. */
    @Test
    void 마지막_시도의_결과를_저장하지_못했으면_실패로_끝낸다() {
        gateway.onRefund(request -> {
            throw new IllegalStateException("예상하지 못한 오류");
        });
        Order order = mismatchedOrder(AMOUNT + 100);

        for (int i = 0; i < 6; i++) {
            refundJob.run();
            passAttemptTime();
        }

        assertThat(gateway.refunds()).hasSize(5);
        assertThat(refundOf(order)).containsEntry("status", "FAILED").containsEntry("attempts", 5);
    }

    @Test
    void 환불_응답이_유실되면_같은_번호로_다시_요청한다() {
        Order order = mismatchedOrder(AMOUNT + 100);
        gateway.onRefund(request -> false);
        refundJob.run();
        gateway.onRefund(request -> true);
        passAttemptTime();
        refundJob.run();

        assertThat(gateway.refunds()).hasSize(2);
        assertThat(gateway.refunds().get(0)).isEqualTo(gateway.refunds().get(1));
        assertThat(refundOf(order)).containsEntry("status", "COMPLETED").containsEntry("attempts", 2);
    }

    @Test
    void 환불_작업이_겹쳐도_한_번만_완료한다() throws Exception {
        for (int i = 0; i < 20; i++) {
            Order order = mismatchedOrder(AMOUNT + 100);
            int before = gateway.refunds().size();

            Concurrently.call(2, () -> {
                refundJob.run();
                return 0;
            });

            assertThat(refundOf(order)).containsEntry("status", "COMPLETED").containsEntry("attempts", 1);
            assertThat(gateway.refunds()).hasSize(before + 1);
        }
    }

    @Test
    void 한_건이_실패해도_나머지를_환불한다() {
        Order broken = mismatchedOrder(AMOUNT + 100);
        Order normal = mismatchedOrder(AMOUNT + 100);
        String brokenReference = referenceOf(broken);
        gateway.onRefund(request -> {
            if (request.reference().equals(brokenReference)) {
                throw new IllegalStateException("예상하지 못한 오류");
            }
            return true;
        });

        refundJob.run();

        assertThat(refundOf(broken)).containsEntry("status", "PENDING");
        assertThat(refundOf(normal)).containsEntry("status", "COMPLETED");
    }

    @Test
    void 결제사를_호출하는_동안_트랜잭션이_없다() {
        AtomicBoolean inTransaction = new AtomicBoolean(true);
        gateway.onRefund(request -> {
            inTransaction.set(TransactionSynchronizationManager.isActualTransactionActive());
            return true;
        });
        mismatchedOrder(AMOUNT + 100);

        refundJob.run();

        assertThat(inTransaction).isFalse();
    }

    /** 다른 금액으로 승인돼 환불을 기다리는 주문. */
    private Order mismatchedOrder(int approvedAmount) {
        Order order = confirmingOrder();
        paymentService.applyNotification(referenceOf(order), new GatewayResult.Approved(approvedAmount));
        assertThat(refundOf(order)).containsEntry("status", "PENDING").containsEntry("attempts", 0);
        return order;
    }

    private void passAttemptTime() {
        jdbc.update("update payment_refund set next_attempt_at = created_at where next_attempt_at is not null");
    }

    private Instant nextAttemptAt() {
        return jdbc.queryForObject("select next_attempt_at from payment_refund", LocalDateTime.class)
                .toInstant(ZoneOffset.UTC);
    }

    /** 결제를 요청했지만 결과를 받지 못한 주문. */
    private Order confirmingOrder() {
        Order order = pay(create(customerWithCart()));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_CONFIRMING);
        return order;
    }

    private Order pay(Order order) {
        return orderPaymentService.pay(order.getMemberId(), order.getOrderNumber(), "tok_approve");
    }

    private record NewCustomer(long id, long addressId) {
    }

    /** 상품 하나를 장바구니에 담은 새 고객. */
    private NewCustomer customerWithCart() {
        String name = "fan-" + customers++;
        long id = members.save(new Member(name + "@example.com", "unused", name, Role.CUSTOMER)).getId();
        long addressId = addressService.add(id, new AddressDetails("Alex Smith", "+44 20 7946 0958", "GB",
                "1 Goodison Road", null, "Liverpool", null, "L4 4EL")).id();
        cartService.add(id, variant, null, null, 1);
        return new NewCustomer(id, addressId);
    }

    private Order create(NewCustomer customer) {
        return orderService.create(customer.id(), "key-1", new NewOrder(customer.addressId(), AMOUNT, false)).order();
    }

    private String referenceOf(Order order) {
        return jdbc.queryForObject("select reference from payment where order_id = ?", String.class, order.getId());
    }

    private String statusOf(Order order) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, order.getId());
    }

    private String reasonOf(Order order, String status) {
        return jdbc.queryForObject("select reason from order_status_change where order_id = ? and to_status = ?",
                String.class, order.getId(), status);
    }

    private Map<String, Object> refundOf(Order order) {
        return jdbc.queryForMap("""
                select r.* from payment_refund r join payment p on p.id = r.payment_id where p.order_id = ?
                """, order.getId());
    }

    private StockLevel level() {
        return inventory.levels(List.of(variant)).get(variant);
    }
}
