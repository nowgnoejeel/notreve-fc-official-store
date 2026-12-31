package com.notrevefc.store.payment.gateway;

/** 결제사. 통신에 실패해도 예외를 던지지 않는다. 승인과 조회는 {@link GatewayResult.Unknown}, 환불은 {@code false}를 반환한다. */
public interface PaymentGateway {

    /**
     * @param reference 결제 번호. 같은 번호로 다시 요청해도 한 번만 결제된다.
     * @param amount 펜스 단위
     */
    GatewayResult approve(String reference, int amount, String cardToken);

    GatewayResult find(String reference);

    /**
     * @param refundReference 환불 번호. 같은 번호로 다시 요청해도 한 번만 환불된다.
     * @param amount 펜스 단위
     * @return 환불됐다고 확인되면 {@code true}. {@code false}여도 이미 환불됐을 수 있으므로 같은 번호로 다시 요청해야 한다.
     */
    boolean refund(String reference, String refundReference, int amount);
}
