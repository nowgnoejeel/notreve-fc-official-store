package com.notrevefc.store.payment.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

/** 주소와 제한 시간은 {@code spring.http.serviceclient.payment}에서 정한다. */
@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = "payment", types = PaymentApi.class)
public class PaymentGatewayConfig {

    @Bean
    PaymentGateway httpPaymentGateway(PaymentApi api) {
        return new HttpPaymentGateway(api);
    }
}
