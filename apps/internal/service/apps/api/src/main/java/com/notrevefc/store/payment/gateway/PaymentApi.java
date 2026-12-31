package com.notrevefc.store.payment.gateway;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/** 결제사의 HTTP API. */
@HttpExchange("/payments")
interface PaymentApi {

    @PostExchange
    PaymentResponse pay(@RequestBody PaymentRequest request);

    @GetExchange("/{reference}")
    PaymentResponse get(@PathVariable String reference);

    @PostExchange("/{reference}/refunds")
    ResponseEntity<Void> refund(@PathVariable String reference, @RequestBody RefundRequest request);

    /** @param amount 펜스 단위 */
    record PaymentRequest(String reference, int amount, String currency, String cardToken) {
    }

    /** @param amount 펜스 단위 */
    record RefundRequest(String refundReference, int amount) {
    }

    /**
     * 결제사가 새 상태를 더하거나 값을 빠뜨려도 해석할 수 있는 형태로 받는다.
     *
     * @param amount 펜스 단위
     */
    record PaymentResponse(String status, Integer amount) {
    }
}
