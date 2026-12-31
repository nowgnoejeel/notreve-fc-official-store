package com.notrevefc.store.order;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static com.notrevefc.store.TestCatalog.kit;
import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.cart.application.CartService;
import com.notrevefc.store.catalog.MarkingChoice;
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
import com.notrevefc.store.order.application.OrderService;
import com.notrevefc.store.order.application.OrderService.NewOrder;
import com.notrevefc.store.order.domain.Order;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class OrderReleaseTest {

    private static final int UK_FEE = 495;
    private static final int PRICE = 5000;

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
    CartService cartService;

    @Autowired
    Inventory inventory;

    @Autowired
    OrderService orderService;

    @Autowired
    OrderExpirationJob expirationJob;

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
    void 결제_전에는_취소할_수_있다() throws Exception {
        long variant = testCatalog.variantId(testCatalog.onSale(kit(8000, null, 1500), Size.M), Size.M);
        inventory.receive(variant, 5, "입고", null);
        cartService.add(fan.id(), variant, new MarkingChoice(null, "O'NEIL", 9), null, 2);
        Order order = order(fan, "key-1", 19000);

        cancel(fan, order).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNumber").value(order.getOrderNumber()))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.items[0].marking.name").value("O'NEIL"))
                .andExpect(jsonPath("$.totalAmount").value(19000 + UK_FEE));

        assertThat(statusOf(order)).isEqualTo("CANCELLED");
        assertThat(level(variant)).isEqualTo(new StockLevel(5, 0));
        assertThat(lastStatusChange(order))
                .containsEntry("from_status", "PENDING_PAYMENT")
                .containsEntry("to_status", "CANCELLED")
                .containsEntry("reason", "Cancelled by customer")
                .containsEntry("member_id", fan.id());
        assertThat(jdbc.queryForMap("select * from stock_change where type = 'RELEASE'"))
                .containsEntry("order_id", order.getId())
                .containsEntry("reason", "Cancelled by customer");
    }

    @Test
    void 끝난_주문은_취소할_수_없다() throws Exception {
        long variant = trainingVariant(5);
        Order cancelled = orderOne(fan, variant);
        cancel(fan, cancelled).andExpect(status().isOk());
        Customer other = customer("other");
        Order expired = orderOne(other, variant);
        passPaymentTime(expired);
        expirationJob.run();
        assertThat(statusOf(expired)).isEqualTo("EXPIRED");

        for (ResultActions result : List.of(cancel(fan, cancelled), cancel(other, expired))) {
            result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ORDER_NOT_CANCELLABLE"));
        }

        assertThat(statusOf(cancelled)).isEqualTo("CANCELLED");
        assertThat(statusOf(expired)).isEqualTo("EXPIRED");
        assertThat(level(variant)).isEqualTo(new StockLevel(5, 0));
        assertThat(releaseCount()).isEqualTo(2);
    }

    @Test
    void 다른_회원의_주문은_취소할_수_없다() throws Exception {
        long variant = trainingVariant(5);
        Order order = orderOne(fan, variant);

        for (ResultActions result : List.of(cancel(customer("other"), order), cancel(fan, "261230-AAAAAAAA"))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        }

        assertThat(statusOf(order)).isEqualTo("PENDING_PAYMENT");
        assertThat(level(variant).reserved()).isEqualTo(1);
    }

    @Test
    void 시간이_지난_주문만_만료시킨다() {
        long variant = trainingVariant(5);
        Order first = orderOne(fan, variant);
        Order second = orderOne(customer("second"), variant);
        Order remaining = orderOne(customer("remaining"), variant);
        passPaymentTime(first);
        passPaymentTime(second);

        expirationJob.run();

        for (Order order : List.of(first, second)) {
            assertThat(statusOf(order)).isEqualTo("EXPIRED");
            assertThat(lastStatusChange(order))
                    .containsEntry("from_status", "PENDING_PAYMENT")
                    .containsEntry("to_status", "EXPIRED")
                    .containsEntry("reason", "Payment time expired")
                    .containsEntry("member_id", null);
        }
        assertThat(statusOf(remaining)).isEqualTo("PENDING_PAYMENT");
        assertThat(level(variant)).isEqualTo(new StockLevel(5, 1));
        assertThat(releaseCount()).isEqualTo(2);
    }

    @Test
    void 한_건이_실패해도_나머지를_만료시킨다() {
        long brokenVariant = trainingVariant(5);
        long variant = trainingVariant(5);
        Order broken = orderOne(fan, brokenVariant);
        Order normal = orderOne(customer("other"), variant);
        passPaymentTime(broken);
        passPaymentTime(normal);
        // 실패하는 주문을 먼저 처리하게 한다.
        jdbc.update("update orders set expires_at = expires_at - interval 1 hour where id = ?", broken.getId());
        jdbc.update("update stock set reserved = 0 where variant_id = ?", brokenVariant);

        expirationJob.run();

        assertThat(statusOf(broken)).isEqualTo("PENDING_PAYMENT");
        assertThat(statusOf(normal)).isEqualTo("EXPIRED");
        assertThat(level(variant)).isEqualTo(new StockLevel(5, 0));
    }

    @Test
    void 취소와_만료와_새_주문이_겹쳐도_한_번만_푼다() throws Exception {
        // 이전 주문의 선점을 풀어야만 새 주문이 성공하는 수량이다.
        long variant = trainingVariant(2);
        cartService.add(fan.id(), variant, null, null, 2);
        Order previous = order(fan, "key-0", 2 * PRICE);

        for (int i = 1; i <= 20; i++) {
            Order overdue = previous;
            passPaymentTime(overdue);
            String key = "key-" + i;
            AtomicInteger turn = new AtomicInteger();

            List<Object> results = Concurrently.call(3, () -> switch (turn.getAndIncrement()) {
                case 0 -> cancel(fan, overdue).andReturn().getResponse().getStatus();
                case 1 -> {
                    expirationJob.run();
                    yield "만료 작업 완료";
                }
                default -> order(fan, key, 2 * PRICE);
            });

            assertThat(results).filteredOn(Integer.class::isInstance).singleElement().isIn(200, 409);
            previous = results.stream().filter(Order.class::isInstance).map(Order.class::cast)
                    .findFirst().orElseThrow();
            assertThat(statusOf(overdue)).isIn("CANCELLED", "EXPIRED");
            assertThat(statusOf(previous)).isEqualTo("PENDING_PAYMENT");
            assertThat(level(variant)).isEqualTo(new StockLevel(2, 2));
            assertThat(releaseCount()).isEqualTo(i);
        }
    }

    @Test
    void 만료_작업을_동시에_실행해도_한_번만_푼다() throws Exception {
        long variant = trainingVariant(5);
        Order order = orderOne(fan, variant);
        passPaymentTime(order);

        Concurrently.call(2, () -> {
            expirationJob.run();
            return null;
        });

        assertThat(statusOf(order)).isEqualTo("EXPIRED");
        assertThat(level(variant)).isEqualTo(new StockLevel(5, 0));
        assertThat(releaseCount()).isEqualTo(1);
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

    private long trainingVariant(int onHand) {
        long variant = testCatalog.variantId(testCatalog.onSale(training(PRICE), Size.M), Size.M);
        inventory.receive(variant, onHand, "입고", null);
        return variant;
    }

    private Order orderOne(Customer customer, long variantId) {
        cartService.add(customer.id(), variantId, null, null, 1);
        return order(customer, "key-1", PRICE);
    }

    /** 장바구니 전체를 주문한다. */
    private Order order(Customer customer, String key, int itemsAmount) {
        return orderService.create(customer.id(), key, new NewOrder(customer.addressId(), itemsAmount + UK_FEE, true))
                .order();
    }

    private ResultActions cancel(Customer customer, Order order) throws Exception {
        return cancel(customer, order.getOrderNumber());
    }

    private ResultActions cancel(Customer customer, String orderNumber) throws Exception {
        return mvc.perform(post("/api/orders/{orderNumber}/cancel", orderNumber).with(csrfCookie())
                .with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                        new LoginMember(customer.id(), Role.CUSTOMER), null,
                        AuthorityUtils.createAuthorityList("ROLE_CUSTOMER")))));
    }

    private void passPaymentTime(Order order) {
        jdbc.update("update orders set expires_at = created_at - interval 1 second where id = ?", order.getId());
    }

    private String statusOf(Order order) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, order.getId());
    }

    private Map<String, Object> lastStatusChange(Order order) {
        return jdbc.queryForMap("select * from order_status_change where order_id = ? order by id desc limit 1",
                order.getId());
    }

    private StockLevel level(long variantId) {
        return inventory.levels(List.of(variantId)).get(variantId);
    }

    private int releaseCount() {
        return jdbc.queryForObject("select count(*) from stock_change where type = 'RELEASE'", Integer.class);
    }
}
