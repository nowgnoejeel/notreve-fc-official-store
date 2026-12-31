package com.notrevefc.store.payment.gateway;

import java.util.function.Supplier;

import com.notrevefc.store.payment.gateway.PaymentApi.PaymentRequest;
import com.notrevefc.store.payment.gateway.PaymentApi.PaymentResponse;
import com.notrevefc.store.payment.gateway.PaymentApi.RefundRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

class HttpPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(HttpPaymentGateway.class);
    private static final String CURRENCY = "GBP";

    private final PaymentApi api;

    HttpPaymentGateway(PaymentApi api) {
        this.api = api;
    }

    @Override
    public GatewayResult approve(String reference, int amount, String cardToken) {
        return call(reference, () -> toResult(api.pay(new PaymentRequest(reference, amount, CURRENCY, cardToken))));
    }

    @Override
    public GatewayResult find(String reference) {
        return call(reference, () -> {
            try {
                return toResult(api.get(reference));
            } catch (HttpClientErrorException.NotFound exception) {
                return new GatewayResult.NotFound();
            }
        });
    }

    @Override
    public boolean refund(String reference, String refundReference, int amount) {
        try {
            return api.refund(reference, new RefundRequest(refundReference, amount)).getStatusCode() == HttpStatus.OK;
        } catch (RestClientException exception) {
            log.warn("환불됐는지 확인하지 못했습니다: {}", refundReference, exception);
            return false;
        }
    }

    private static GatewayResult call(String reference, Supplier<GatewayResult> request) {
        try {
            return request.get();
        } catch (RestClientException exception) {
            log.warn("결제사의 결과를 알 수 없습니다: {}", reference, exception);
            return new GatewayResult.Unknown();
        }
    }

    private static GatewayResult toResult(PaymentResponse response) {
        return response == null
                ? new GatewayResult.Unknown() : GatewayResult.of(response.status(), response.amount());
    }
}
