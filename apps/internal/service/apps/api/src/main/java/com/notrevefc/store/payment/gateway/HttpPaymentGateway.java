package com.notrevefc.store.payment.gateway;

import java.util.function.Supplier;

import com.notrevefc.store.payment.gateway.PaymentApi.PaymentRequest;
import com.notrevefc.store.payment.gateway.PaymentApi.PaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static GatewayResult call(String reference, Supplier<GatewayResult> request) {
        try {
            return request.get();
        } catch (RestClientException exception) {
            log.warn("결제사의 결과를 알 수 없습니다: {}", reference, exception);
            return new GatewayResult.Unknown();
        }
    }

    private static GatewayResult toResult(PaymentResponse response) {
        if (response == null || response.status() == null) {
            return new GatewayResult.Unknown();
        }
        return switch (response.status()) {
            case "APPROVED" -> response.amount() == null
                    ? new GatewayResult.Unknown() : new GatewayResult.Approved(response.amount());
            case "DECLINED" -> new GatewayResult.Declined();
            default -> new GatewayResult.Unknown();
        };
    }
}
