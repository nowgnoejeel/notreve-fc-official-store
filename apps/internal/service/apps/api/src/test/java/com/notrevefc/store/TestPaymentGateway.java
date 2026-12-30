package com.notrevefc.store;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.notrevefc.store.payment.gateway.GatewayResult;
import com.notrevefc.store.payment.gateway.PaymentGateway;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Primary;

/** 결과를 정할 수 있는 결제사 대역. 정하지 않으면 요청한 금액을 승인한다. */
@TestComponent
@Primary
public class TestPaymentGateway implements PaymentGateway {

    private final List<Approval> approvals = new CopyOnWriteArrayList<>();
    private volatile ApprovalHandler approvalHandler;

    TestPaymentGateway() {
        reset();
    }

    public void reset() {
        approvals.clear();
        approvalHandler = approval -> new GatewayResult.Approved(approval.amount());
    }

    /** 승인 요청을 받으면 할 일과 돌려줄 결과를 정한다. */
    public void onApprove(ApprovalHandler handler) {
        approvalHandler = handler;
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
        throw new UnsupportedOperationException("조회 결과를 정하지 않았습니다.");
    }

    public record Approval(String reference, int amount, String cardToken) {
    }

    public interface ApprovalHandler {

        GatewayResult handle(Approval approval);
    }
}
