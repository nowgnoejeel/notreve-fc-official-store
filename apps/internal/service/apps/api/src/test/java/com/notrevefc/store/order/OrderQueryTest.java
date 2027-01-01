package com.notrevefc.store.order;

import static com.notrevefc.store.TestCatalog.kit;
import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;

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
import com.notrevefc.store.order.application.OrderCancelService;
import com.notrevefc.store.order.application.OrderExpirationJob;
import com.notrevefc.store.order.application.OrderPaymentService;
import com.notrevefc.store.order.application.OrderService;
import com.notrevefc.store.order.application.OrderService.NewOrder;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.payment.application.RefundJob;
import com.notrevefc.store.payment.gateway.GatewayResult;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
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
class OrderQueryTest {

    private static final int UK_FEE = 495;
    private static final int PRICE = 5000;
    private static final String MY_ORDERS = "/api/orders";
    private static final String ALL_ORDERS = "/api/admin/orders";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    @Autowired
    TestCatalog testCatalog;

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
    OrderCancelService orderCancelService;

    @Autowired
    OrderExpirationJob expirationJob;

    @Autowired
    TestPaymentGateway gateway;

    @Autowired
    OrderPaymentService orderPaymentService;

    @Autowired
    RefundJob refundJob;

    private Customer fan;
    private Customer other;

    @BeforeEach
    void 비우고_고객을_만든다() {
        StoreTables.clear(jdbc);
        jdbc.update("delete from member");
        gateway.reset();
        fan = customer("fan");
        other = customer("other");
    }

    /** 다른 테스트가 회원을 지울 수 있도록 배송지를 남기지 않는다. */
    @AfterEach
    void 배송지를_비운다() {
        jdbc.update("update member set default_address_id = null");
        jdbc.update("delete from member_address");
    }

    @Test
    void 내_주문만_최신순으로_보인다() throws Exception {
        long training = trainingVariant();
        long kit = kitVariant();
        cartService.add(fan.id(), training, null, null, 3);
        Order first = order(fan, "key-1", 3 * PRICE);
        cartService.add(fan.id(), kit, null, null, 1);
        Order second = order(fan, "key-2", 3 * PRICE + 8000);
        cartService.add(other.id(), training, null, null, 1);
        Order others = order(other, "key-1", PRICE);

        asCustomer(fan, MY_ORDERS).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].orderNumber").value(
                        contains(second.getOrderNumber(), first.getOrderNumber())))
                .andExpect(jsonPath("$.items[*].status").value(contains("PENDING_PAYMENT", "CANCELLED")))
                .andExpect(jsonPath("$.items[*].firstProductName").value(contains("트레이닝", "트레이닝")))
                .andExpect(jsonPath("$.items[*].itemCount").value(contains(2, 1)))
                .andExpect(jsonPath("$.items[0].totalAmount").value(3 * PRICE + 8000 + UK_FEE))
                .andExpect(jsonPath("$.items[0].expiresAt").value(second.getExpiresAt().toString()))
                .andExpect(jsonPath("$.items[0].createdAt").value(second.getCreatedAt().toString()))
                .andExpect(jsonPath("$.items[0].memberId").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.pageSize").value(24))
                .andExpect(jsonPath("$.totalCount").value(2));
        asCustomer(fan, MY_ORDERS + "?page=1&pageSize=1")
                .andExpect(jsonPath("$.items[*].orderNumber").value(contains(first.getOrderNumber())))
                .andExpect(jsonPath("$.totalCount").value(2));
        asCustomer(customer("newcomer"), MY_ORDERS).andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
        for (String orderNumber : List.of(others.getOrderNumber(), "261230-AAAAAAAA")) {
            expectNotFound(asCustomer(fan, MY_ORDERS + "/" + orderNumber));
        }
    }

    @Test
    void 주문_상세를_보여준다() throws Exception {
        Order order = customisedOrder();

        expectCustomisedOrder(asCustomer(fan, MY_ORDERS + "/" + order.getOrderNumber()), order)
                .andExpect(jsonPath("$.memberId").doesNotExist())
                .andExpect(jsonPath("$.statusChanges").doesNotExist());
    }

    @Test
    void 상품의_현재_대표_사진을_보여준다() throws Exception {
        long training = testCatalog.onSale(training(PRICE), Size.M);
        long kit = testCatalog.onSale(kit(8000, null, 1500), Size.M);
        cartService.add(fan.id(), receive(training), null, null, 1);
        cartService.add(fan.id(), receive(kit), null, null, 1);
        Order order = order(fan, "key-1", PRICE + 8000);

        expectImages(order, "/images/test-" + training + ".png", "/images/test-" + kit + ".png");

        // 주문한 뒤에 사진을 바꾸면 지난 주문에도 바뀐 사진이 나온다.
        jdbc.update("update product_image set file_name = 'changed.png' where product_id = ?", training);
        expectImages(order, "/images/changed.png", "/images/test-" + kit + ".png");

        jdbc.update("delete from product_image where product_id = ?", training);
        expectImages(order, null, "/images/test-" + kit + ".png");
    }

    /** 목록에는 첫 상품의 사진만 있다. 고객과 관리자가 같은 사진을 본다. */
    private void expectImages(Order order, String first, String second) throws Exception {
        for (ResultActions detail : List.of(asCustomer(fan, MY_ORDERS + "/" + order.getOrderNumber()),
                asAdmin(ALL_ORDERS + "/" + order.getOrderNumber()))) {
            detail.andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].imageUrl").value(contains(first, second)));
        }
        for (ResultActions list : List.of(asCustomer(fan, MY_ORDERS), asAdmin(ALL_ORDERS))) {
            list.andExpect(status().isOk()).andExpect(jsonPath("$.items[*].imageUrl").value(contains(first)));
        }
    }

    @Test
    void 관리자는_모든_주문을_상태와_번호로_찾는다() throws Exception {
        long training = trainingVariant();
        Order expired = orderOne(fan, "key-1", training);
        jdbc.update("update orders set expires_at = created_at - interval 1 second");
        expirationJob.run();
        Order pending = orderOne(other, "key-1", training);

        asAdmin(ALL_ORDERS).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].orderNumber").value(
                        contains(pending.getOrderNumber(), expired.getOrderNumber())))
                .andExpect(jsonPath("$.items[*].memberId").value(contains((int) other.id(), (int) fan.id())))
                .andExpect(jsonPath("$.items[*].orderId").value(
                        contains(pending.getId().intValue(), expired.getId().intValue())))
                .andExpect(jsonPath("$.items[0].status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.items[0].recipient").value("Alex Smith"))
                .andExpect(jsonPath("$.items[0].firstProductName").value("트레이닝"))
                .andExpect(jsonPath("$.items[0].itemCount").value(1))
                .andExpect(jsonPath("$.items[0].totalAmount").value(PRICE + UK_FEE))
                .andExpect(jsonPath("$.items[0].expiresAt").value(pending.getExpiresAt().toString()))
                .andExpect(jsonPath("$.items[0].createdAt").value(pending.getCreatedAt().toString()))
                .andExpect(jsonPath("$.totalCount").value(2));
        expectOnly(asAdmin(ALL_ORDERS + "?status=EXPIRED"), expired);
        expectOnly(asAdmin(ALL_ORDERS + "?orderNumber= " + pending.getOrderNumber() + " "), pending);
        expectOnly(asAdmin(ALL_ORDERS + "?orderId=" + expired.getId()), expired);
        expectOnly(asAdmin(ALL_ORDERS + "?page=1&pageSize=1"), expired);
        asAdmin(ALL_ORDERS + "?orderNumber= ").andExpect(jsonPath("$.totalCount").value(2));
        for (String nothing : List.of("status=EXPIRED&orderNumber=" + pending.getOrderNumber(),
                "orderNumber=" + pending.getOrderNumber().substring(0, 10), "orderId=" + (pending.getId() + 1))) {
            asAdmin(ALL_ORDERS + "?" + nothing).andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isEmpty());
        }
        asAdmin(ALL_ORDERS + "?status=NONE").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[*].field").value(contains("status")));
    }

    @Test
    void 관리자는_상태_이력을_본다() throws Exception {
        Order order = customisedOrder();
        orderCancelService.cancel(fan.id(), order.getOrderNumber());

        expectCustomisedOrder(asAdmin(ALL_ORDERS + "/" + order.getOrderNumber()), order)
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.memberId").value(fan.id()))
                .andExpect(jsonPath("$.customisationAgreedAt").value(order.getCreatedAt().toString()))
                .andExpect(jsonPath("$.statusChanges.length()").value(2))
                .andExpect(jsonPath("$.statusChanges[0].from").value(nullValue()))
                .andExpect(jsonPath("$.statusChanges[0].to").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.statusChanges[0].reason").value(nullValue()))
                .andExpect(jsonPath("$.statusChanges[0].memberId").value(fan.id()))
                .andExpect(jsonPath("$.statusChanges[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.statusChanges[1].from").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.statusChanges[1].to").value("CANCELLED"))
                .andExpect(jsonPath("$.statusChanges[1].reason").value("Cancelled by customer"))
                .andExpect(jsonPath("$.statusChanges[1].memberId").value(fan.id()))
                .andExpect(jsonPath("$.statusChanges[1].createdAt").isNotEmpty());
        expectNotFound(asAdmin(ALL_ORDERS + "/261230-AAAAAAAA"));
    }

    @Test
    void 관리자_주문_상세에_결제와_환불이_보인다() throws Exception {
        long training = trainingVariant();
        Order paid = orderOne(fan, "key-1", training);
        asAdmin(ALL_ORDERS + "/" + paid.getOrderNumber()).andExpect(status().isOk())
                .andExpect(jsonPath("$.payment").value(nullValue()));

        orderPaymentService.pay(fan.id(), paid.getOrderNumber(), "tok_approve");
        asAdmin(ALL_ORDERS + "/" + paid.getOrderNumber())
                .andExpect(jsonPath("$.payment.status").value("APPROVED"))
                .andExpect(jsonPath("$.payment.amount").value(PRICE + UK_FEE))
                .andExpect(jsonPath("$.payment.approvedAmount").value(PRICE + UK_FEE))
                .andExpect(jsonPath("$.payment.requestedAt").isNotEmpty())
                .andExpect(jsonPath("$.payment.refundStatus").value(nullValue()))
                .andExpect(jsonPath("$.payment.refundAmount").value(nullValue()))
                .andExpect(jsonPath("$.payment.refundReason").value(nullValue()));

        gateway.onApprove(approval -> new GatewayResult.Approved(approval.amount() + 100));
        Order refunded = orderOne(other, "key-1", training);
        orderPaymentService.pay(other.id(), refunded.getOrderNumber(), "tok_amount_mismatch");
        refundJob.run();
        asAdmin(ALL_ORDERS + "/" + refunded.getOrderNumber())
                .andExpect(jsonPath("$.payment.amount").value(PRICE + UK_FEE))
                .andExpect(jsonPath("$.payment.approvedAmount").value(PRICE + UK_FEE + 100))
                .andExpect(jsonPath("$.payment.refundStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.payment.refundAmount").value(PRICE + UK_FEE + 100))
                .andExpect(jsonPath("$.payment.refundReason").value("Approved amount mismatch"));
        asCustomer(fan, MY_ORDERS + "/" + paid.getOrderNumber()).andExpect(status().isOk())
                .andExpect(jsonPath("$.payment").doesNotExist());
    }

    @Test
    void 고객은_관리자_조회를_쓸_수_없다() throws Exception {
        Order order = orderOne(fan, "key-1", trainingVariant());

        for (String url : List.of(ALL_ORDERS, ALL_ORDERS + "/" + order.getOrderNumber())) {
            asCustomer(fan, url).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        }
    }

    @Test
    void 주문이_늘어도_쿼리_수가_같다() throws Exception {
        long training = trainingVariant();
        orderOne(fan, "key-1", training);
        order(fan, "key-2", PRICE);
        long customerStatements = statements(() -> asCustomer(fan, MY_ORDERS), 2);
        long adminStatements = statements(() -> asAdmin(ALL_ORDERS), 2);

        for (int i = 3; i <= 20; i++) {
            order(fan, "key-" + i, PRICE);
        }

        assertThat(statements(() -> asCustomer(fan, MY_ORDERS), 20)).isEqualTo(customerStatements);
        assertThat(statements(() -> asAdmin(ALL_ORDERS), 20)).isEqualTo(adminStatements);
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

    private long trainingVariant() {
        return receive(testCatalog.onSale(training(PRICE), Size.M));
    }

    private long kitVariant() {
        return receive(testCatalog.onSale(kit(8000, null, 1500), Size.M));
    }

    private long receive(long productId) {
        long variant = testCatalog.variantId(productId, Size.M);
        inventory.receive(variant, 100, "입고", null);
        return variant;
    }

    private Order orderOne(Customer customer, String key, long variantId) {
        cartService.add(customer.id(), variantId, null, null, 1);
        return order(customer, key, PRICE);
    }

    /** 마킹과 배지가 있는 유니폼 2벌. */
    private Order customisedOrder() {
        long product = testCatalog.onSale(kit(8000, null, 1500), Size.M);
        long variant = receive(product);
        long badge = badgeService.add("Reimerp League Player", 700).getId();
        productAdminService.changeBadges(product, Set.of(badge));
        cartService.add(fan.id(), variant, new MarkingChoice(null, "O'NEIL", 9), badge, 2);
        return order(fan, "key-1", 20400);
    }

    private static ResultActions expectCustomisedOrder(ResultActions result, Order order) throws Exception {
        return result.andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNumber").value(order.getOrderNumber()))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].productName").value("홈 유니폼"))
                .andExpect(jsonPath("$.items[0].size").value("M"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(8000))
                .andExpect(jsonPath("$.items[0].marking.name").value("O'NEIL"))
                .andExpect(jsonPath("$.items[0].marking.number").value(9))
                .andExpect(jsonPath("$.items[0].marking.price").value(1500))
                .andExpect(jsonPath("$.items[0].badge.name").value("Reimerp League Player"))
                .andExpect(jsonPath("$.items[0].badge.price").value(700))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].amount").value(20400))
                .andExpect(jsonPath("$.itemsAmount").value(20400))
                .andExpect(jsonPath("$.shippingFee").value(UK_FEE))
                .andExpect(jsonPath("$.totalAmount").value(20400 + UK_FEE))
                .andExpect(jsonPath("$.address.recipient").value("Alex Smith"))
                .andExpect(jsonPath("$.address.countryCode").value("GB"))
                .andExpect(jsonPath("$.address.postalCode").value("L4 4EL"))
                .andExpect(jsonPath("$.expiresAt").value(order.getExpiresAt().toString()))
                .andExpect(jsonPath("$.createdAt").value(order.getCreatedAt().toString()));
    }

    /** 장바구니 전체를 주문한다. */
    private Order order(Customer customer, String key, int itemsAmount) {
        return orderService.create(customer.id(), key, new NewOrder(customer.addressId(), itemsAmount + UK_FEE, true))
                .order();
    }

    private ResultActions asCustomer(Customer customer, String url) throws Exception {
        return perform(new LoginMember(customer.id(), Role.CUSTOMER), url);
    }

    private ResultActions asAdmin(String url) throws Exception {
        return perform(new LoginMember(0L, Role.ADMIN), url);
    }

    private ResultActions perform(LoginMember loginMember, String url) throws Exception {
        return mvc.perform(get(url).with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                loginMember, null, AuthorityUtils.createAuthorityList("ROLE_" + loginMember.role().name())))));
    }

    private static void expectOnly(ResultActions result, Order order) throws Exception {
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].orderNumber").value(contains(order.getOrderNumber())));
    }

    private static void expectNotFound(ResultActions result) throws Exception {
        result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    private interface Request {
        ResultActions send() throws Exception;
    }

    private long statements(Request request, int expectedItems) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        request.send().andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(expectedItems));
        long count = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return count;
    }
}
