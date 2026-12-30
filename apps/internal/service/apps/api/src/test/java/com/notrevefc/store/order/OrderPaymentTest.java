package com.notrevefc.store.order;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestPaymentGateway;
import com.notrevefc.store.cart.CartLine;
import com.notrevefc.store.cart.application.CartService;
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
import com.notrevefc.store.order.application.OrderReleaseService;
import com.notrevefc.store.order.application.OrderService;
import com.notrevefc.store.order.application.OrderService.NewOrder;
import com.notrevefc.store.order.domain.Order;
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
import org.springframework.transaction.support.TransactionSynchronizationManager;

@IntegrationTest
class OrderPaymentTest {

    private static final int UK_FEE = 495;
    private static final int PRICE = 5000;
    private static final String CARD = "tok_approve";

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
    OrderReleaseService orderReleaseService;

    @Autowired
    OrderExpirationJob expirationJob;

    private Customer fan;
    private long variant;

    @BeforeEach
    void 비우고_상품과_고객을_만든다() {
        StoreTables.clear(jdbc);
        jdbc.update("delete from member");
        gateway.reset();
        fan = customer("fan");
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
    void 승인되면_주문을_확정한다() throws Exception {
        Order order = order(fan, "key-1", 2);

        pay(fan, order).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNumber").value(order.getOrderNumber()))
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.totalAmount").value(2 * PRICE + UK_FEE));

        assertThat(level()).isEqualTo(new StockLevel(3, 0));
        assertThat(cartService.lines(fan.id())).isEmpty();
        assertThat(statusChanges(order)).containsExactly("PENDING_PAYMENT", "PAYMENT_CONFIRMING", "PAID");
        assertThat(gateway.approvals()).singleElement().satisfies(approval -> {
            assertThat(approval.amount()).isEqualTo(2 * PRICE + UK_FEE);
            assertThat(approval.cardToken()).isEqualTo(CARD);
            assertThat(payment(order))
                    .containsEntry("reference", approval.reference())
                    .containsEntry("member_id", fan.id())
                    .containsEntry("amount", 2 * PRICE + UK_FEE)
                    .containsEntry("approved_amount", 2 * PRICE + UK_FEE)
                    .containsEntry("status", "APPROVED")
                    .containsEntry("next_check_at", null)
                    .doesNotContainEntry("resolved_at", null);
        });
    }

    @Test
    void 거절되면_선점을_풀고_장바구니는_남긴다() throws Exception {
        gateway.onApprove(approval -> new GatewayResult.Declined());
        Order order = order(fan, "key-1", 2);

        pay(fan, order).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAYMENT_FAILED"));

        assertThat(level()).isEqualTo(new StockLevel(5, 0));
        assertThat(cartService.lines(fan.id())).extracting(CartLine::quantity).containsExactly(2);
        assertThat(jdbc.queryForObject("""
                select reason from order_status_change where order_id = ? and to_status = 'PAYMENT_FAILED'
                """, String.class, order.getId())).isEqualTo("결제 거절");
        assertThat(payment(order)).containsEntry("status", "DECLINED").containsEntry("approved_amount", null)
                .containsEntry("next_check_at", null);

        gateway.reset();
        Order retried = createOrder(fan, "key-2", 2);
        pay(fan, retried).andExpect(jsonPath("$.status").value("PAID"));
        assertThat(level()).isEqualTo(new StockLevel(3, 0));
    }

    @Test
    void 결과를_모르면_확인_중으로_남긴다() throws Exception {
        gateway.onApprove(approval -> new GatewayResult.Unknown());
        Order order = order(fan, "key-1", 2);

        pay(fan, order).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAYMENT_CONFIRMING"));
        passPaymentTime(order);
        expirationJob.run();

        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");
        assertThat(level()).isEqualTo(new StockLevel(5, 2));
        assertThat(cartService.lines(fan.id())).hasSize(1);
        assertThat(payment(order)).containsEntry("status", "REQUESTED").containsEntry("resolved_at", null);
        assertThat(jdbc.queryForObject("""
                select timestampdiff(microsecond, requested_at, next_check_at) from payment
                """, Long.class)).isEqualTo(10_000_000);
    }

    /** 결제사는 이미 처리했을 수 있으므로 실패로 응답하지 않는다. */
    @Test
    void 반영에_실패하면_확인_중으로_남긴다() throws Exception {
        List<TestPaymentGateway.ApprovalHandler> failures = List.of(
                approval -> new GatewayResult.Approved(approval.amount() + 100),
                approval -> {
                    throw new IllegalStateException("예상하지 못한 오류");
                },
                approval -> {
                    jdbc.update("update stock set reserved = 0 where variant_id = ?", variant);
                    return new GatewayResult.Approved(approval.amount());
                });

        for (int i = 0; i < failures.size(); i++) {
            gateway.onApprove(failures.get(i));
            Customer customer = customer("customer-" + i);
            Order order = order(customer, "key-1", 1);

            pay(customer, order).andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("PAYMENT_CONFIRMING"));

            assertThat(payment(order)).containsEntry("status", "REQUESTED").containsEntry("approved_amount", null);
            assertThat(cartService.lines(customer.id())).hasSize(1);
            assertThat(level().onHand()).isEqualTo(5);
        }
    }

    @Test
    void 연달아_결제해도_한_번만_요청한다() throws Exception {
        Order order = order(fan, "key-1", 2);

        assertThat(Concurrently.send(10, () -> pay(fan, order))).containsOnly(200);
        pay(fan, order).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));

        assertThat(gateway.approvals()).hasSize(1);
        assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isEqualTo(1);
        assertThat(level()).isEqualTo(new StockLevel(3, 0));
    }

    @Test
    void 결제하는_동안_더_담은_수량은_남는다() throws Exception {
        gateway.onApprove(approval -> {
            cartService.add(fan.id(), variant, null, null, 1);
            return new GatewayResult.Approved(approval.amount());
        });
        Order order = order(fan, "key-1", 2);

        pay(fan, order).andExpect(jsonPath("$.status").value("PAID"));

        assertThat(cartService.lines(fan.id())).extracting(CartLine::quantity).containsExactly(1);
    }

    @Test
    void 결제할_수_없는_주문은_거절한다() throws Exception {
        Order cancelled = order(fan, "key-1", 1);
        orderReleaseService.cancel(fan.id(), cancelled.getOrderNumber());
        Order expired = createOrder(fan, "key-2", 1);
        passPaymentTime(expired);
        expirationJob.run();
        assertThat(statusOf(expired)).isEqualTo("EXPIRED");
        gateway.onApprove(approval -> new GatewayResult.Declined());
        Order failed = createOrder(fan, "key-3", 1);
        pay(fan, failed).andExpect(jsonPath("$.status").value("PAYMENT_FAILED"));
        gateway.reset();
        Order overdue = createOrder(fan, "key-4", 1);
        passPaymentTime(overdue);

        for (Order order : List.of(cancelled, expired, failed, overdue)) {
            String before = statusOf(order);
            pay(fan, order).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ORDER_NOT_PAYABLE"));
            assertThat(statusOf(order)).isEqualTo(before);
        }
        assertThat(gateway.approvals()).isEmpty();
    }

    @Test
    void 다른_회원의_주문은_결제할_수_없다() throws Exception {
        Order order = order(fan, "key-1", 1);

        for (ResultActions result : List.of(pay(customer("other"), order.getOrderNumber(), CARD),
                pay(fan, "261230-AAAAAAAA", CARD))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        }

        assertThat(statusOf(order)).isEqualTo("PENDING_PAYMENT");
        assertThat(gateway.approvals()).isEmpty();
    }

    @Test
    void 만료와_결제가_겹쳐도_재고가_맞는다() throws Exception {
        inventory.receive(variant, 95, "입고", null);
        int paid = 0;

        for (int i = 1; i <= 20; i++) {
            jdbc.update("delete from cart_item");
            gateway.reset();
            Order order = order(fan, "key-" + i, 2);
            // 결제와 만료 중 어느 쪽이 먼저인지 매번 달라지게 한다.
            jdbc.update("update orders set expires_at = utc_timestamp(6) + interval ? microsecond where id = ?",
                    i * 1000, order.getId());
            AtomicInteger turn = new AtomicInteger();

            List<Integer> results = Concurrently.call(2, () -> {
                if (turn.getAndIncrement() == 0) {
                    return pay(fan, order).andReturn().getResponse().getStatus();
                }
                while (statusOf(order).equals("PENDING_PAYMENT")) {
                    expirationJob.run();
                }
                return 0;
            });

            if (results.contains(200)) {
                paid++;
                assertThat(statusOf(order)).isEqualTo("PAID");
            } else {
                assertThat(results).contains(409);
                assertThat(statusOf(order)).isEqualTo("EXPIRED");
                assertThat(gateway.approvals()).isEmpty();
            }
            assertThat(level()).isEqualTo(new StockLevel(100 - 2 * paid, 0));
        }
    }

    @Test
    void 결제_확인_중에는_취소할_수_없다() throws Exception {
        gateway.onApprove(approval -> new GatewayResult.Unknown());
        Order order = order(fan, "key-1", 1);
        pay(fan, order).andExpect(jsonPath("$.status").value("PAYMENT_CONFIRMING"));

        mvc.perform(post("/api/orders/{orderNumber}/cancel", order.getOrderNumber()).with(csrfCookie())
                        .with(authentication(login(fan))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_CANCELLABLE"));

        assertThat(statusOf(order)).isEqualTo("PAYMENT_CONFIRMING");
        assertThat(level()).isEqualTo(new StockLevel(5, 1));
    }

    @Test
    void 결제사를_호출하는_동안_트랜잭션이_없다() throws Exception {
        AtomicBoolean inTransaction = new AtomicBoolean(true);
        gateway.onApprove(approval -> {
            inTransaction.set(TransactionSynchronizationManager.isActualTransactionActive());
            return new GatewayResult.Approved(approval.amount());
        });

        pay(fan, order(fan, "key-1", 1)).andExpect(jsonPath("$.status").value("PAID"));

        assertThat(inTransaction).isFalse();
    }

    @Test
    void 카드_토큰을_저장하지_않는다() throws Exception {
        Order order = order(fan, "key-1", 1);
        for (String body : List.of("{}", "{\"cardToken\": null}", card(""), card("tok_"), card("4242424242424242"),
                card("tok_APPROVE"), card("tok_" + "a".repeat(41)))) {
            payWithBody(fan, order.getOrderNumber(), body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }
        assertThat(statusOf(order)).isEqualTo("PENDING_PAYMENT");
        assertThat(gateway.approvals()).isEmpty();

        pay(fan, order).andExpect(status().isOk());

        assertThat(payment(order).toString()).contains("APPROVED").doesNotContain(CARD);
    }

    /** 영국 배송지가 하나 있는 회원. */
    private record Customer(long id, long addressId) {
    }

    private Customer customer(String name) {
        long id = members.save(new Member(name + "@example.com", "unused", name, Role.CUSTOMER)).getId();
        long addressId = addressService.add(id, new AddressDetails("Alex Smith", "+44 20 7946 0958", "GB",
                "1 Goodison Road", null, "Liverpool", null, "L4 4EL")).id();
        return new Customer(id, addressId);
    }

    /** 장바구니에 담고 주문한다. */
    private Order order(Customer customer, String key, int quantity) {
        cartService.add(customer.id(), variant, null, null, quantity);
        return createOrder(customer, key, quantity);
    }

    private Order createOrder(Customer customer, String key, int quantity) {
        return orderService.create(customer.id(), key,
                new NewOrder(customer.addressId(), quantity * PRICE + UK_FEE, false)).order();
    }

    private ResultActions pay(Customer customer, Order order) throws Exception {
        return pay(customer, order.getOrderNumber(), CARD);
    }

    private ResultActions pay(Customer customer, String orderNumber, String cardToken) throws Exception {
        return payWithBody(customer, orderNumber, card(cardToken));
    }

    private ResultActions payWithBody(Customer customer, String orderNumber, String body) throws Exception {
        return mvc.perform(post("/api/orders/{orderNumber}/payment", orderNumber).with(csrfCookie())
                .with(authentication(login(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static String card(String token) {
        return "{\"cardToken\": \"%s\"}".formatted(token);
    }

    private static UsernamePasswordAuthenticationToken login(Customer customer) {
        return UsernamePasswordAuthenticationToken.authenticated(new LoginMember(customer.id(), Role.CUSTOMER), null,
                AuthorityUtils.createAuthorityList("ROLE_CUSTOMER"));
    }

    private void passPaymentTime(Order order) {
        jdbc.update("update orders set expires_at = created_at - interval 1 second where id = ?", order.getId());
    }

    private String statusOf(Order order) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, order.getId());
    }

    private List<String> statusChanges(Order order) {
        return jdbc.queryForList("select to_status from order_status_change where order_id = ? order by id",
                String.class, order.getId());
    }

    private Map<String, Object> payment(Order order) {
        return jdbc.queryForMap("select * from payment where order_id = ?", order.getId());
    }

    private StockLevel level() {
        return inventory.levels(List.of(variant)).get(variant);
    }
}
