package com.notrevefc.store;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;

import com.notrevefc.store.payment.gateway.GatewayResult;
import com.notrevefc.store.payment.gateway.PaymentGateway;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Primary;

/** 결과를 정할 수 있는 결제사 대역. 정하지 않으면 요청한 금액을 승인하고 환불하며, 조회하면 결과를 모른다고 답한다. */
@TestComponent
@Primary
public class TestPaymentGateway implements PaymentGateway {

    private final List<Approval> approvals = new CopyOnWriteArrayList<>();
    private final List<String> finds = new CopyOnWriteArrayList<>();
    private final List<RefundRequest> refunds = new CopyOnWriteArrayList<>();
    private volatile ApprovalHandler approvalHandler;
    private volatile Function<String, GatewayResult> findHandler;
    private volatile Predicate<RefundRequest> refundHandler;

    TestPaymentGateway() {
        reset();
    }

    public void reset() {
        approvals.clear();
        finds.clear();
        refunds.clear();
        approvalHandler = approval -> new GatewayResult.Approved(approval.amount());
        findHandler = reference -> new GatewayResult.Unknown();
        refundHandler = request -> true;
    }

    /** 승인 요청을 받으면 할 일과 돌려줄 결과를 정한다. */
    public void onApprove(ApprovalHandler handler) {
        approvalHandler = handler;
    }

    /** 결제 번호로 조회하면 돌려줄 결과를 정한다. */
    public void onFind(Function<String, GatewayResult> handler) {
        findHandler = handler;
    }

    /** 환불 요청을 받으면 할 일과 성공했는지를 정한다. */
    public void onRefund(Predicate<RefundRequest> handler) {
        refundHandler = handler;
    }

    /** 지금까지 받은 환불 요청. */
    public List<RefundRequest> refunds() {
        return List.copyOf(refunds);
    }

    /** 지금까지 조회한 결제 번호. */
    public List<String> finds() {
        return List.copyOf(finds);
    }

    /** 지금까지 받은 승인 요청. */
    public List<Approval> approvals() {
        return List.copyOf(approvals);
    }

    @Override
    public GatewayResult approve(String reference, int amount, String cardToken) {
        Approval approval = new Approval(reference, amount, cardToken);
        approvals.add(approval);
        return approvalHandler.handle(approval);
    }

    @Override
    public GatewayResult find(String reference) {
        finds.add(reference);
        return findHandler.apply(reference);
    }

    @Override
    public boolean refund(String reference, String refundReference, int amount) {
        RefundRequest request = new RefundRequest(reference, refundReference, amount);
        refunds.add(request);
        return refundHandler.test(request);
    }

    public record RefundRequest(String reference, String refundReference, int amount) {
    }

    public record Approval(String reference, int amount, String cardToken) {
    }

    public interface ApprovalHandler {

        GatewayResult handle(Approval approval);
    }
}
