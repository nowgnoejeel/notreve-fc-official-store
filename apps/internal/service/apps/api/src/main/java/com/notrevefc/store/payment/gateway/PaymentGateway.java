package com.notrevefc.store.payment.gateway;

/** 결제사. 통신에 실패해도 예외 대신 {@link GatewayResult.Unknown}을 반환한다. */
public interface PaymentGateway {

    /**
     * @param reference 결제 번호. 같은 번호로 다시 요청해도 한 번만 결제된다.
     * @param amount 펜스 단위
     */
    GatewayResult approve(String reference, int amount, String cardToken);

    GatewayResult find(String reference);
}
