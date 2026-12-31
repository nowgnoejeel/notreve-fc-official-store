package com.notrevefc.store.payment;

import static com.notrevefc.store.CsrfCookie.csrfCookie;
import static com.notrevefc.store.TestCatalog.training;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestCatalog;
import com.notrevefc.store.TestPaymentGateway;
import com.notrevefc.store.cart.application.CartService;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.member.LoginMember;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 사람이 확인해야 하는 결제를 빠짐없이 올리고, 풀리면 닫는지 확인한다. */
@IntegrationTest
class PaymentReviewTest {

    private static final int UK_FEE = 495;
    private static final int PRICE = 5000;
    private static final int AMOUNT = PRICE + UK_FEE;
    private static final long ADMIN_ID = 7;
    private static final String REVIEWS = "/api/admin/payment-reviews";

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
    void 확인이_필요한_결제를_올린다() throws Exception {
        Order unknown = unresolvedOrder();
        checkJob.run();
        Order mismatched = mismatchedOrder();
        failRefund();

        list("").andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].type").value(
                        contains("REFUND_FAILED", "AMOUNT_MISMATCH", "RESULT_UNKNOWN")))
                .andExpect(jsonPath("$.items[*].orderId").value(contains(mismatched.getId().intValue(),
                        mismatched.getId().intValue(), unknown.getId().intValue())))
                .andExpect(jsonPath("$.items[*].amount").value(contains(AMOUNT, AMOUNT, AMOUNT)))
                .andExpect(jsonPath("$.items[*].approvedAmount").value(
                        contains(is(AMOUNT + 100), is(AMOUNT + 100), nullValue(Integer.class))))
                .andExpect(jsonPath("$.items[*].refundStatus").value(
                        contains(is("FAILED"), is("FAILED"), nullValue(String.class))))
                .andExpect(jsonPath("$.items[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.items[0].resolvedAt").value(nullValue()))
                .andExpect(jsonPath("$.items[0].resolvedBy").value(nullValue()))
                .andExpect(jsonPath("$.items[0].note").value(nullValue()))
                .andExpect(jsonPath("$.pageSize").value(24))
                .andExpect(jsonPath("$.totalCount").value(3));
        list("?page=1&pageSize=1").andExpect(jsonPath("$.items[*].type").value(contains("AMOUNT_MISMATCH")));
        list("?resolved=true").andExpect(jsonPath("$.items").isEmpty());
        list("?resolved=none").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    /** 실패로 끝난 결제가 다른 금액으로 늦게 승인돼도 결제사에 확인해야 한다. */
    @Test
    void 실패한_결제가_다른_금액으로_승인돼도_올린다() {
        Order order = confirmingOrder();
        paymentService.applyNotification(referenceOf(order), new GatewayResult.NotFound());

        paymentService.applyNotification(referenceOf(order), new GatewayResult.Approved(AMOUNT + 100));

        assertThat(review("AMOUNT_MISMATCH")).containsEntry("resolved_at", null);
    }

    @Test
    void 문제가_풀리면_자동으로_닫는다() throws Exception {
        for (GatewayResult result : List.of(new GatewayResult.Approved(AMOUNT), new GatewayResult.Declined(),
                new GatewayResult.NotFound())) {
            Order order = unresolvedOrder();
            paymentService.applyNotification(referenceOf(order), new GatewayResult.Unknown());
            assertThat(reviewOf(order, "RESULT_UNKNOWN")).containsEntry("resolved_at", null);

            paymentService.applyNotification(referenceOf(order), result);

            expectClosedBySystem(reviewOf(order, "RESULT_UNKNOWN"));
        }
        mismatchedOrder();
        failRefund();
        gateway.onRefund(request -> true);
        retryRefund(idOf("REFUND_FAILED")).andExpect(status().isNoContent());
        assertThat(review("REFUND_FAILED")).containsEntry("resolved_at", null);

        refundJob.run();

        expectClosedBySystem(review("REFUND_FAILED"));
        // 금액이 다른 까닭은 환불한 뒤에도 사람이 확인해야 한다.
        assertThat(review("AMOUNT_MISMATCH")).containsEntry("resolved_at", null);
        list("?resolved=true").andExpect(jsonPath("$.totalCount").value(4));
    }

    @Test
    void 관리자가_메모를_남기고_닫는다() throws Exception {
        Order order = unresolvedOrder();
        long id = idOf("RESULT_UNKNOWN");
        for (String note : List.of("", "  ", "가".repeat(201))) {
            resolve(id, note).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[*].field").value(contains("note")));
        }

        resolve(id, " " + "가".repeat(200) + " ").andExpect(status().isNoContent());

        list("").andExpect(jsonPath("$.items").isEmpty());
        list("?resolved=true").andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].resolvedAt").isNotEmpty())
                .andExpect(jsonPath("$.items[0].resolvedBy").value(ADMIN_ID))
                .andExpect(jsonPath("$.items[0].note").value("가".repeat(200)));
        resolve(id, "다시").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PAYMENT_REVIEW_ALREADY_RESOLVED"));
        resolve(id + 1, "없음").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAYMENT_REVIEW_NOT_FOUND"));

        // 나중에 저절로 풀려도 관리자가 남긴 기록은 바뀌지 않는다.
        Map<String, Object> closed = review("RESULT_UNKNOWN");
        paymentService.applyNotification(referenceOf(order), new GatewayResult.Approved(AMOUNT));
        assertThat(review("RESULT_UNKNOWN")).isEqualTo(closed);
    }

    @Test
    void 환불을_다시_시도한다() throws Exception {
        Order order = mismatchedOrder();
        expectNotRetryable(idOf("AMOUNT_MISMATCH"));
        failRefund();
        long id = idOf("REFUND_FAILED");
        resolve(id, "결제사에 문의함").andExpect(status().isNoContent());

        // 또 실패하면 닫았던 항목이 다시 열린다.
        retryRefund(id).andExpect(status().isNoContent());
        assertThat(refund()).containsEntry("status", "PENDING").containsEntry("attempts", 0);
        failRefund();
        assertThat(review("REFUND_FAILED")).containsEntry("id", id).containsEntry("resolved_at", null)
                .containsEntry("resolved_by", null).containsEntry("note", null);

        gateway.onRefund(request -> true);
        retryRefund(id).andExpect(status().isNoContent());
        refundJob.run();

        assertThat(refund()).containsEntry("status", "COMPLETED").containsEntry("attempts", 1);
        assertThat(gateway.refunds()).hasSize(11).extracting("refundReference").containsOnly(refund().get("reference"));
        expectNotRetryable(id);
        retryRefund(id + 100).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAYMENT_REVIEW_NOT_FOUND"));
        assertThat(statusOf(order)).isEqualTo("CANCELLED");
    }

    @Test
    void 환불이_없으면_다시_시도할_수_없다() throws Exception {
        unresolvedOrder();

        expectNotRetryable(idOf("RESULT_UNKNOWN"));
    }

    @Test
    void 고객은_확인_목록을_볼_수_없다() throws Exception {
        unresolvedOrder();
        long id = idOf("RESULT_UNKNOWN");

        for (MockHttpServletRequestBuilder request : List.of(get(REVIEWS),
                post(REVIEWS + "/" + id + "/resolve").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\": \"메모\"}"),
                post(REVIEWS + "/" + id + "/retry-refund"))) {
            perform(new LoginMember(1L, Role.CUSTOMER), request).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        }
        assertThat(review("RESULT_UNKNOWN")).containsEntry("resolved_at", null);
    }

    private ResultActions list(String query) throws Exception {
        return asAdmin(get(REVIEWS + query));
    }

    private ResultActions resolve(long id, String note) throws Exception {
        return asAdmin(post(REVIEWS + "/" + id + "/resolve").contentType(MediaType.APPLICATION_JSON)
                .content("{\"note\": \"" + note + "\"}"));
    }

    private ResultActions retryRefund(long id) throws Exception {
        return asAdmin(post(REVIEWS + "/" + id + "/retry-refund"));
    }

    private void expectNotRetryable(long id) throws Exception {
        retryRefund(id).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REFUND_NOT_RETRYABLE"));
    }

    private ResultActions asAdmin(MockHttpServletRequestBuilder request) throws Exception {
        return perform(new LoginMember(ADMIN_ID, Role.ADMIN), request);
    }

    private ResultActions perform(LoginMember loginMember, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(csrfCookie())
                .with(authentication(UsernamePasswordAuthenticationToken.authenticated(loginMember, null,
                        AuthorityUtils.createAuthorityList("ROLE_" + loginMember.role().name())))));
    }

    private static void expectClosedBySystem(Map<String, Object> review) {
        assertThat(review).doesNotContainEntry("resolved_at", null).containsEntry("resolved_by", null)
                .containsEntry("note", null);
    }

    private Map<String, Object> review(String type) {
        return jdbc.queryForMap("select * from payment_review where type = ?", type);
    }

    private Map<String, Object> reviewOf(Order order, String type) {
        return jdbc.queryForMap("""
                select r.* from payment_review r join payment p on p.id = r.payment_id
                where p.order_id = ? and r.type = ?
                """, order.getId(), type);
    }

    private long idOf(String type) {
        return (long) review(type).get("id");
    }

    private Map<String, Object> refund() {
        return jdbc.queryForMap("select * from payment_refund");
    }

    /** 30분이 지나도록 결과를 몰라 만료된 주문. */
    private Order unresolvedOrder() {
        Order order = confirmingOrder();
        jdbc.update("update payment set requested_at = requested_at - interval 30 minute where order_id = ?",
                order.getId());
        checkJob.run();
        assertThat(statusOf(order)).isEqualTo("EXPIRED");
        return order;
    }

    /** 다른 금액으로 승인돼 환불을 기다리는 주문. */
    private Order mismatchedOrder() {
        Order order = confirmingOrder();
        paymentService.applyNotification(referenceOf(order), new GatewayResult.Approved(AMOUNT + 100));
        return order;
    }

    /** 등록된 환불을 정한 횟수만큼 실패시킨다. */
    private void failRefund() {
        gateway.onRefund(request -> false);
        for (int i = 0; i < 5; i++) {
            refundJob.run();
            jdbc.update("update payment_refund set next_attempt_at = created_at where next_attempt_at is not null");
        }
        assertThat(refund()).containsEntry("status", "FAILED");
    }

    /** 결제를 요청했지만 결과를 받지 못한 주문. */
    private Order confirmingOrder() {
        String name = "fan-" + customers++;
        long memberId = members.save(new Member(name + "@example.com", "unused", name, Role.CUSTOMER)).getId();
        long addressId = addressService.add(memberId, new AddressDetails("Alex Smith", "+44 20 7946 0958", "GB",
                "1 Goodison Road", null, "Liverpool", null, "L4 4EL")).id();
        cartService.add(memberId, variant, null, null, 1);
        Order order = orderService.create(memberId, "key-1", new NewOrder(addressId, AMOUNT, false)).order();
        Order paid = orderPaymentService.pay(memberId, order.getOrderNumber(), "tok_approve");
        assertThat(paid.getStatus()).isEqualTo(OrderStatus.PAYMENT_CONFIRMING);
        return paid;
    }

    private String referenceOf(Order order) {
        return jdbc.queryForObject("select reference from payment where order_id = ?", String.class, order.getId());
    }

    private String statusOf(Order order) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, order.getId());
    }
}
