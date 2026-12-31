package com.notrevefc.store.notification;

import static com.notrevefc.store.TestCatalog.kit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestEmailSender;
import com.notrevefc.store.TestEmailSender.SentEmail;
import com.notrevefc.store.TestPaymentGateway;
import com.notrevefc.store.cart.CartLine;
import com.notrevefc.store.cart.application.CartService;
import com.notrevefc.store.catalog.MarkingChoice;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.inventory.StockLevel;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.member.Role;
import com.notrevefc.store.member.application.AddressService;
import com.notrevefc.store.member.domain.Member;
import com.notrevefc.store.member.domain.MemberRepository;
import com.notrevefc.store.notification.application.EmailJob;
import com.notrevefc.store.order.application.OrderCancelService;
import com.notrevefc.store.order.application.OrderExpirationJob;
import com.notrevefc.store.order.application.OrderFulfillmentService;
import com.notrevefc.store.order.application.OrderPaymentService;
import com.notrevefc.store.order.application.OrderService;
import com.notrevefc.store.order.application.OrderService.NewOrder;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.payment.application.PaymentCheckJob;
import com.notrevefc.store.payment.application.PaymentService;
import com.notrevefc.store.payment.gateway.GatewayResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.transaction.support.TransactionTemplate;

/** 주문이 바뀔 때 알맞은 메일이 저장되고 보내지는지 확인한다. */
@IntegrationTest
class OrderEmailTest {

    private static final long ADMIN_ID = 77;
    private static final int UK_FEE = 495;
    private static final int PRICE = 8000;
    private static final String EMAIL = "fan@example.com";

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestCatalog testCatalog;

    @Autowired
    TestPaymentGateway gateway;

    @Autowired
    TestEmailSender sender;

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
    OrderFulfillmentService orderFulfillmentService;

    @Autowired
    OrderCancelService orderCancelService;

    @Autowired
    OrderExpirationJob expirationJob;

    @Autowired
    PaymentService paymentService;

    @Autowired
    PaymentCheckJob checkJob;

    @Autowired
    EmailJob emailJob;

    @Autowired
    TransactionTemplate transaction;

    private long fanId;
    private long addressId;
    private long variant;
    private int orderCount;

    @BeforeEach
    void 비우고_상품과_고객을_만든다() {
        StoreTables.clear(jdbc);
        jdbc.update("delete from member");
        gateway.reset();
        sender.reset();
        fanId = members.save(new Member(EMAIL, "unused", "fan", Role.CUSTOMER)).getId();
        addressId = addressService.add(fanId, new AddressDetails("Alex Smith", "+44 20 7946 0958", "GB",
                "1 Goodison Road", null, "Liverpool", null, "L4 4EL")).id();
        variant = testCatalog.variantId(testCatalog.onSale(kit(PRICE, null, 1500), Size.M), Size.M);
        inventory.receive(variant, 5, "입고", null);
    }

    /** 다른 테스트가 회원을 지울 수 있도록 배송지를 남기지 않는다. */
    @AfterEach
    void 배송지를_비운다() {
        jdbc.update("update member set default_address_id = null");
        jdbc.update("delete from member_address");
    }

    @Test
    void 결제가_완료되면_확정_메일을_보낸다() throws Exception {
        gateway.onApprove(approval -> new GatewayResult.Unknown());
        cartService.add(fanId, variant, new MarkingChoice(null, "PICKFORD", 1), null, 2);
        Order order = pay(create(2 * (PRICE + 1500)));
        emailJob.run();
        assertThat(sender.attempts()).isEmpty();

        Concurrently.call(10, () -> {
            approve(order, order.getTotalAmount());
            return 0;
        });

        SentEmail email = onlyEmail();
        assertThat(email.recipient()).isEqualTo(EMAIL);
        assertThat(email.subject())
                .isEqualTo("[Notreve FC] Your order is confirmed (%s)".formatted(order.getOrderNumber()));
        assertThat(email.body()).contains("- 홈 유니폼 / M / PICKFORD 1 / Qty 2 / £190.00\n", "Total: £194.95\n");
    }

    @Test
    void 발송하면_송장번호를_알린다() {
        Order order = paidOrder();
        ignoreEmails();
        orderFulfillmentService.prepare(ADMIN_ID, order.getOrderNumber());
        orderFulfillmentService.ship(ADMIN_ID, order.getOrderNumber(), "Royal Mail", "AB123456789GB");

        SentEmail email = onlyEmail();
        assertThat(email.recipient()).isEqualTo(EMAIL);
        assertThat(email.subject()).contains("Your order has been shipped", order.getOrderNumber());
        assertThat(email.body()).contains("Carrier: Royal Mail\n", "Tracking number: AB123456789GB\n");

        orderFulfillmentService.deliver(ADMIN_ID, order.getOrderNumber());
        emailJob.run();
        assertThat(sender.attempts()).hasSize(1);
    }

    @Test
    void 결제된_주문을_취소하면_메일을_보낸다() {
        Order byCustomer = paidOrder();
        ignoreEmails();
        orderCancelService.cancel(fanId, byCustomer.getOrderNumber());
        expectCancelEmail(byCustomer, "Cancelled by customer");

        Order byAdmin = paidOrder();
        ignoreEmails();
        orderCancelService.cancelByAdmin(ADMIN_ID, byAdmin.getOrderNumber(), "상품 파손", true);
        expectCancelEmail(byAdmin, "상품 파손");

        gateway.onApprove(approval -> new GatewayResult.Unknown());
        Order mismatched = pay(createOne());
        ignoreEmails();
        approve(mismatched, mismatched.getTotalAmount() + 100);
        expectCancelEmail(mismatched, "Approved amount mismatch");

        jdbc.update("delete from cart_item");
        Order late = pay(createOne());
        jdbc.update("update payment set requested_at = requested_at - interval 30 minute where order_id = ?",
                late.getId());
        checkJob.run();
        assertThat(statusOf(late)).isEqualTo("EXPIRED");
        jdbc.update("update stock set on_hand = 0");
        ignoreEmails();
        approve(late, late.getTotalAmount());
        expectCancelEmail(late, "Out of stock");
    }

    @Test
    void 결제하지_않은_주문은_메일을_보내지_않는다() {
        Order cancelled = createOne();
        orderCancelService.cancel(fanId, cancelled.getOrderNumber());
        Order replaced = create(PRICE);
        Order expired = create(PRICE);
        jdbc.update("update orders set expires_at = created_at - interval 1 second where id = ?", expired.getId());
        expirationJob.run();
        gateway.onApprove(approval -> new GatewayResult.Declined());
        Order declined = pay(create(PRICE));

        assertThat(List.of(statusOf(cancelled), statusOf(replaced), statusOf(expired), statusOf(declined)))
                .containsExactly("CANCELLED", "CANCELLED", "EXPIRED", "PAYMENT_FAILED");
        assertThat(jdbc.queryForObject("select count(*) from email", Integer.class)).isZero();
    }

    @Test
    void 메일_서버가_꺼져도_주문이_완료되고_복구_후_보낸다() {
        sender.onSend(email -> {
            throw new MailSendException("연결할 수 없습니다");
        });
        Order order = paidOrder();
        emailJob.run();
        assertThat(statusOf(order)).isEqualTo("PAID");
        assertThat(sender.attempts()).hasSize(1);

        sender.reset();
        jdbc.update("update email set next_attempt_at = created_at");

        assertThat(onlyEmail().subject()).contains("Your order is confirmed", order.getOrderNumber());
    }

    @Test
    void 메일을_저장하지_못하면_주문도_되돌린다() {
        Order order = paidOrder();
        jdbc.update("""
                insert into email (order_id, type, recipient, subject, body, status, attempts, created_at)
                values (?, 'ORDER_CANCELLED', 'x', 'x', 'x', 'SENT', 1, utc_timestamp(6))
                """, order.getId());

        assertThatThrownBy(() -> orderCancelService.cancelByAdmin(ADMIN_ID, order.getOrderNumber(), "상품 파손", true))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(statusOf(order)).isEqualTo("PAID");
        assertThat(jdbc.queryForObject("select count(*) from payment_refund", Integer.class)).isZero();
        assertThat(inventory.levels(List.of(variant)).get(variant)).isEqualTo(new StockLevel(4, 0));
    }

    /** 결제를 반영하기 시작한 뒤에 더 담아도 장바구니를 옛 값으로 읽지 않는지 확인한다. */
    @Test
    void 결제를_반영하는_동안_더_담은_수량은_남는다() {
        gateway.onApprove(approval -> new GatewayResult.Unknown());
        cartService.add(fanId, variant, null, null, 2);
        Order order = pay(create(2 * PRICE));

        CompletableFuture<Void> approval = transaction.execute(status -> {
            cartService.lockLines(fanId);
            jdbc.update("update cart_item set quantity = quantity + 1");
            CompletableFuture<Void> waiting = CompletableFuture.runAsync(
                    () -> approve(order, order.getTotalAmount()));
            // 장바구니 잠금을 기다리는 동안에는 끝나지 않는다.
            assertThat(waiting).failsWithin(500, TimeUnit.MILLISECONDS);
            return waiting;
        });

        assertThat(approval).succeedsWithin(10, TimeUnit.SECONDS);
        assertThat(cartService.lines(fanId)).extracting(CartLine::quantity).containsExactly(1);
        assertThat(onlyEmail().body()).contains("/ Qty 2 /");
    }

    private Order createOne() {
        cartService.add(fanId, variant, null, null, 1);
        return create(PRICE);
    }

    /** 장바구니 전체를 주문한다. */
    private Order create(int itemsAmount) {
        return orderService.create(fanId, "key-" + ++orderCount, new NewOrder(addressId, itemsAmount + UK_FEE, true))
                .order();
    }

    private Order pay(Order order) {
        return orderPaymentService.pay(fanId, order.getOrderNumber(), "tok_approve");
    }

    private Order paidOrder() {
        Order order = pay(createOne());
        assertThat(statusOf(order)).isEqualTo("PAID");
        return order;
    }

    private void approve(Order order, int amount) {
        paymentService.applyNotification(jdbc.queryForObject("select reference from payment where order_id = ?",
                String.class, order.getId()), new GatewayResult.Approved(amount));
    }

    /** 지금까지 저장된 메일을 보내고 잊는다. */
    private void ignoreEmails() {
        emailJob.run();
        sender.reset();
    }

    private SentEmail onlyEmail() {
        emailJob.run();
        assertThat(sender.attempts()).hasSize(1);
        return sender.attempts().getFirst();
    }

    private void expectCancelEmail(Order order, String reason) {
        assertThat(statusOf(order)).isEqualTo("CANCELLED");
        SentEmail email = onlyEmail();
        assertThat(email.recipient()).isEqualTo(EMAIL);
        assertThat(email.subject()).contains("Your order has been cancelled", order.getOrderNumber());
        assertThat(email.body()).contains("Reason: " + reason + "\n", "refunded in full");
    }

    private String statusOf(Order order) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, order.getId());
    }
}
