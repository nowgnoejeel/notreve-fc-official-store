package com.notrevefc.store.payment;

import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestPaymentGateway;
import com.notrevefc.store.cart.application.CartService;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.common.BusinessException;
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
import com.notrevefc.store.order.domain.OrderErrorCode;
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

/** 주문이 끝난 뒤에 승인이 도착했을 때 재고와 돈이 맞는지 확인한다. */
@IntegrationTest
class LateApprovalTest {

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
    RefundJob refundJob;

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
    void 만료된_뒤_승인되면_재고가_있을_때_확정한다() {
        Order order = expiredOrder();
        assertThat(level()).isEqualTo(new StockLevel(5, 0));

        approve(order);

        assertThat(statusOf(order)).isEqualTo("PAID");
        assertThat(paymentStatusOf(order)).isEqualTo("APPROVED");
        assertThat(level()).isEqualTo(new StockLevel(4, 0));
        assertThat(cartService.lines(order.getMemberId())).isEmpty();
        assertThat(refundCount()).isZero();

        approve(order);
        assertThat(level()).isEqualTo(new StockLevel(4, 0));
    }

    @Test
    void 만료된_뒤_승인됐는데_재고가_없으면_환불한다() {
        Order order = expiredOrder();
        jdbc.update("update stock set on_hand = 1 where variant_id = ?", variant);
        buy();
        assertThat(level()).isEqualTo(new StockLevel(0, 0));

        approve(order);

        assertThat(statusOf(order)).isEqualTo("CANCELLED");
        assertThat(reasonOf(order, "CANCELLED")).isEqualTo("Out of stock");
        assertThat(paymentStatusOf(order)).isEqualTo("APPROVED");
        assertThat(level()).isEqualTo(new StockLevel(0, 0));
        assertThat(cartService.lines(order.getMemberId())).hasSize(1);

        refundJob.run();
        assertThat(refundOf(order)).containsEntry("status", "COMPLETED").containsEntry("amount", AMOUNT)
                .containsEntry("reason", "Out of stock");
    }

    @Test
    void 남은_재고_1개에_늦은_승인과_새_주문이_겹친다() throws Exception {
        for (int i = 0; i < 20; i++) {
            jdbc.update("update stock set on_hand = 1, reserved = 0 where variant_id = ?", variant);
            Order late = expiredOrder();
            NewCustomer customer = customerWithCart();
            AtomicInteger turn = new AtomicInteger();

            List<Boolean> ordered = Concurrently.call(2, () -> {
                if (turn.getAndIncrement() == 0) {
                    approve(late);
                    return false;
                }
                try {
                    create(customer);
                    return true;
                } catch (BusinessException exception) {
                    assertThat(exception.errorCode()).isEqualTo(OrderErrorCode.OUT_OF_STOCK);
                    return false;
                }
            });

            if (ordered.contains(true)) {
                assertThat(statusOf(late)).isEqualTo("CANCELLED");
                assertThat(refundOf(late)).containsEntry("status", "PENDING").containsEntry("amount", AMOUNT);
                assertThat(level()).isEqualTo(new StockLevel(1, 1));
            } else {
                assertThat(statusOf(late)).isEqualTo("PAID");
                assertThat(refundCount(late)).isZero();
                assertThat(level()).isEqualTo(new StockLevel(0, 0));
            }
        }
    }

    @Test
    void 실패로_끝난_뒤_승인되면_환불한다() {
        for (int amount : new int[] {AMOUNT, AMOUNT + 100}) {
            Order order = confirmingOrder();
            paymentService.applyNotification(referenceOf(order), new GatewayResult.NotFound());
            assertThat(statusOf(order)).isEqualTo("PAYMENT_FAILED");

            approve(order, amount);
            approve(order, amount);

            assertThat(statusOf(order)).isEqualTo("PAYMENT_FAILED");
            assertThat(level()).isEqualTo(new StockLevel(5, 0));
            assertThat(refundCount(order)).isEqualTo(1);
            assertThat(refundOf(order)).containsEntry("amount", amount);
        }
    }

    @Test
    void 거절된_결제의_승인은_무시한다() {
        Order order = confirmingOrder();
        paymentService.applyNotification(referenceOf(order), new GatewayResult.Declined());

        approve(order);

        assertThat(paymentStatusOf(order)).isEqualTo("DECLINED");
        assertThat(statusOf(order)).isEqualTo("PAYMENT_FAILED");
        assertThat(refundCount()).isZero();
    }

    @Test
    void 만료된_뒤_결제되지_않은_것으로_밝혀지면_주문은_그대로_둔다() {
        Order declined = expiredOrder();
        Order notFound = expiredOrder();

        paymentService.applyNotification(referenceOf(declined), new GatewayResult.Declined());
        paymentService.applyNotification(referenceOf(notFound), new GatewayResult.NotFound());

        assertThat(paymentStatusOf(declined)).isEqualTo("DECLINED");
        assertThat(paymentStatusOf(notFound)).isEqualTo("FAILED");
        assertThat(List.of(statusOf(declined), statusOf(notFound))).containsOnly("EXPIRED");
        assertThat(level()).isEqualTo(new StockLevel(5, 0));
    }

    @Test
    void 결과를_모르는_결제는_24시간까지_조회한다() {
        Order order = expiredOrder();
        assertThat(nextCheckSeconds(order)).isEqualTo(40 * 60);
        checkJob.run();
        assertThat(gateway.finds()).isEmpty();

        // 요청하고 지난 시간과, 그때 조회한 뒤 다음에 조회할 시각(분). 더 조회하지 않으면 비어 있다.
        Integer[][] schedule = {{40, 50}, {55, 60}, {23 * 60 + 40, 23 * 60 + 50}, {23 * 60 + 50, null}};
        for (int i = 0; i < schedule.length; i++) {
            passSeconds(order, schedule[i][0] * 60);
            checkJob.run();
            checkJob.run();

            assertThat(gateway.finds()).as("%d분 뒤", schedule[i][0]).hasSize(i + 1);
            Integer next = schedule[i][1];
            assertThat(nextCheckSeconds(order)).as("%d분 뒤", schedule[i][0])
                    .isEqualTo(next == null ? null : Long.valueOf(next * 60));
        }

        passSeconds(order, 24 * 60 * 60);
        checkJob.run();
        assertThat(gateway.finds()).hasSize(schedule.length);
        assertThat(nextCheckSeconds(order)).isNull();
        assertThat(paymentStatusOf(order)).isEqualTo("UNKNOWN");

        approve(order);
        assertThat(statusOf(order)).isEqualTo("PAID");
    }

    @Test
    void 만료된_뒤에도_조회해서_확정한다() {
        Order order = expiredOrder();
        gateway.onFind(reference -> new GatewayResult.Approved(AMOUNT));

        passSeconds(order, 40 * 60);
        checkJob.run();

        assertThat(statusOf(order)).isEqualTo("PAID");
        assertThat(nextCheckSeconds(order)).isNull();
    }

    /** 결과를 모른 채 30분이 지나 만료된 주문. */
    private Order expiredOrder() {
        Order order = confirmingOrder();
        passSeconds(order, 30 * 60);
        checkJob.run();
        assertThat(statusOf(order)).isEqualTo("EXPIRED");
        assertThat(paymentStatusOf(order)).isEqualTo("UNKNOWN");
        return order;
    }

    /** 다른 고객이 하나를 사 간다. */
    private void buy() {
        gateway.onApprove(approval -> new GatewayResult.Approved(approval.amount()));
        assertThat(pay(create(customerWithCart())).getStatus()).isEqualTo(OrderStatus.PAID);
    }

    private void approve(Order order) {
        approve(order, AMOUNT);
    }

    private void approve(Order order, int amount) {
        paymentService.applyNotification(referenceOf(order), new GatewayResult.Approved(amount));
    }

    /** 결제를 요청하고 시간이 지난 것처럼 바꾼다. 조회할 시각도 지나 있게 한다. */
    private void passSeconds(Order order, int seconds) {
        jdbc.update("""
                update payment set requested_at = utc_timestamp(6) - interval ? second,
                    next_check_at = requested_at + interval 10 second
                where order_id = ?
                """, seconds, order.getId());
    }

    /** 요청하고 몇 초 뒤에 조회할지. 더 조회하지 않으면 {@code null}. */
    private Long nextCheckSeconds(Order order) {
        return jdbc.queryForObject("""
                select timestampdiff(second, requested_at, next_check_at) from payment where order_id = ?
                """, Long.class, order.getId());
    }

    private String paymentStatusOf(Order order) {
        return jdbc.queryForObject("select status from payment where order_id = ?", String.class, order.getId());
    }

    private int refundCount() {
        return jdbc.queryForObject("select count(*) from payment_refund", Integer.class);
    }

    private int refundCount(Order order) {
        return jdbc.queryForObject("""
                select count(*) from payment_refund r join payment p on p.id = r.payment_id where p.order_id = ?
                """, Integer.class, order.getId());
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
