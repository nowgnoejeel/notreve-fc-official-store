package com.notrevefc.store.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import com.notrevefc.store.payment.gateway.GatewayResult;
import com.notrevefc.store.payment.gateway.GatewayResult.Approved;
import com.notrevefc.store.payment.gateway.GatewayResult.Declined;
import com.notrevefc.store.payment.gateway.GatewayResult.NotFound;
import com.notrevefc.store.payment.gateway.GatewayResult.Unknown;
import com.notrevefc.store.payment.gateway.PaymentGateway;
import com.notrevefc.store.payment.gateway.PaymentGatewayConfig;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.HttpClientAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.imperative.ImperativeHttpClientAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.service.HttpServiceClientPropertiesAutoConfiguration;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.micrometer.metrics.autoconfigure.MetricsAutoConfiguration;
import org.springframework.boot.micrometer.metrics.autoconfigure.export.simple.SimpleMetricsExportAutoConfiguration;
import org.springframework.boot.micrometer.observation.autoconfigure.ObservationAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.RestClientObservationAutoConfiguration;
import org.springframework.boot.restclient.autoconfigure.service.HttpServiceClientAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.json.JsonMapper;

/** 실제 HTTP로 가짜 결제사의 응답을 받아 결과로 바꾸는지 확인한다. */
@SpringBootTest(classes = HttpPaymentGatewayTest.GatewayOnly.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.http.serviceclient.payment.read-timeout=500ms")
class HttpPaymentGatewayTest {

    private static final String REFERENCE = "3f0c9a52-6f0e-4b7e-9a43-0d3f8f1f2a11";
    private static final String REFUND_REFERENCE = "8d1f4c30-2b7a-4f0e-8a51-6c9e2d7b3f44";
    private static final HttpServer SERVER = startServer();

    private static volatile HttpHandler handler;

    @Autowired
    PaymentGateway gateway;

    @Autowired
    MeterRegistry meters;

    @DynamicPropertySource
    static void 결제사_주소를_바꾼다(DynamicPropertyRegistry registry) {
        registry.add("spring.http.serviceclient.payment.base-url",
                () -> "http://localhost:" + SERVER.getAddress().getPort());
    }

    @AfterEach
    void 응답을_지운다() {
        handler = null;
        meters.clear();
    }

    @AfterAll
    static void 서버를_끈다() {
        SERVER.stop(0);
    }

    @Test
    void 승인을_요청한다() {
        String[] received = new String[3];
        handler = exchange -> {
            received[0] = exchange.getRequestMethod();
            received[1] = exchange.getRequestURI().getPath();
            received[2] = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            respond(exchange, 200, payment("APPROVED", 5495));
        };

        assertThat(approve()).isEqualTo(new Approved(5495));

        assertThat(received[0]).isEqualTo("POST");
        assertThat(received[1]).isEqualTo("/payments");
        JsonMapper json = JsonMapper.shared();
        assertThat(json.readTree(received[2])).isEqualTo(json.readTree("""
                {"reference": "%s", "amount": 5495, "currency": "GBP", "cardToken": "tok_approve"}
                """.formatted(REFERENCE)));
    }

    @Test
    void 결제를_조회한다() {
        String[] received = new String[2];
        handler = exchange -> {
            received[0] = exchange.getRequestMethod();
            received[1] = exchange.getRequestURI().getPath();
            respond(exchange, 200, payment("APPROVED", 5495));
        };

        assertThat(gateway.find(REFERENCE)).isEqualTo(new Approved(5495));

        assertThat(received).containsExactly("GET", "/payments/" + REFERENCE);
    }

    @Test
    void 결제사_응답을_결과로_바꾼다() {
        // 요청과 다른 금액으로 승인해도 승인된 금액을 그대로 알린다.
        expectBoth(200, payment("APPROVED", 5595), new Approved(5595));
        expectBoth(200, payment("DECLINED", 5495), new Declined());
        expectBoth(200, payment("PROCESSING", 5495), new Unknown());
        expectBoth(200, payment("NEW_STATUS", 5495), new Unknown());
        expectBoth(200, "{\"status\": \"APPROVED\"}", new Unknown());
        expectBoth(200, "{\"status\": \"APPR", new Unknown());
        expectBoth(200, "", new Unknown());
        expectBoth(400, "{}", new Unknown());
        expectBoth(500, "{}", new Unknown());
    }

    /** 결제를 요청한 직후의 404는 결제가 없다는 뜻이 아니므로 조회할 때만 기록이 없다고 본다. */
    @Test
    void 조회할_때만_기록이_없다고_본다() {
        handler = exchange -> respond(exchange, 404, "{}");

        assertThat(gateway.find(REFERENCE)).isEqualTo(new NotFound());
        assertThat(approve()).isEqualTo(new Unknown());
    }

    @Test
    void 제한_시간_안에_응답이_없으면_결과를_모른다() {
        CountDownLatch finished = new CountDownLatch(1);
        try {
            handler = exchange -> await(finished);
            assertThat(approve()).isEqualTo(new Unknown());
            assertThat(gateway.find(REFERENCE)).isEqualTo(new Unknown());

            // 헤더만 보내고 본문을 끝내지 않는다.
            handler = exchange -> {
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, 100);
                exchange.getResponseBody().flush();
                await(finished);
            };
            assertThat(approve()).isEqualTo(new Unknown());
        } finally {
            finished.countDown();
        }
    }

    @Test
    void 연결이_끊기면_결과를_모른다() {
        handler = HttpExchange::close;

        assertThat(approve()).isEqualTo(new Unknown());
        assertThat(gateway.find(REFERENCE)).isEqualTo(new Unknown());
    }

    @Test
    void 연결하지_못하면_결과를_모른다() {
        new ApplicationContextRunner().withUserConfiguration(GatewayOnly.class)
                .withPropertyValues("spring.http.serviceclient.payment.base-url=http://localhost:1")
                .run(context -> {
                    PaymentGateway unreachable = context.getBean(PaymentGateway.class);
                    assertThat(unreachable.approve(REFERENCE, 5495, "tok_approve")).isEqualTo(new Unknown());
                    assertThat(unreachable.find(REFERENCE)).isEqualTo(new Unknown());
                });
    }

    @Test
    void 환불을_요청한다() {
        String[] received = new String[3];
        handler = exchange -> {
            received[0] = exchange.getRequestMethod();
            received[1] = exchange.getRequestURI().getPath();
            received[2] = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            respond(exchange, 200, "{\"status\": \"REFUNDED\"}");
        };

        assertThat(refund()).isTrue();

        assertThat(received[0]).isEqualTo("POST");
        assertThat(received[1]).isEqualTo("/payments/" + REFERENCE + "/refunds");
        JsonMapper json = JsonMapper.shared();
        assertThat(json.readTree(received[2])).isEqualTo(json.readTree("""
                {"refundReference": "%s", "amount": 5495}
                """.formatted(REFUND_REFERENCE)));
    }

    @Test
    void 환불은_200만_성공으로_본다() {
        for (int status : new int[] {202, 400, 404, 409, 500, 502}) {
            handler = exchange -> respond(exchange, status, "{}");
            assertThat(refund()).as("%d", status).isFalse();
        }
        handler = HttpExchange::close;
        assertThat(refund()).isFalse();

        CountDownLatch finished = new CountDownLatch(1);
        try {
            handler = exchange -> await(finished);
            assertThat(refund()).isFalse();
        } finally {
            finished.countDown();
        }
    }

    @Test
    void 결제사_호출_시간을_잰다() {
        handler = exchange -> respond(exchange, 200, payment("APPROVED", 5495));

        approve();
        gateway.find(REFERENCE);
        refund();

        assertThat(meters.get("http.client.requests").timers())
                .extracting(timer -> timer.getId().getTag("uri") + " " + timer.count())
                .containsExactlyInAnyOrder("/payments 1", "/payments/{reference} 1",
                        "/payments/{reference}/refunds 1");
        assertThat(meters.getMeters()).allSatisfy(meter -> assertThat(meter.getId().getTags())
                .noneMatch(tag -> tag.getValue().contains(REFERENCE)));
    }

    @Test
    void 시간을_넘긴_호출도_실패로_잰다() {
        CountDownLatch finished = new CountDownLatch(1);
        try {
            handler = exchange -> await(finished);
            approve();
        } finally {
            finished.countDown();
        }

        assertThat(meters.get("http.client.requests").tag("outcome", "UNKNOWN")
                .tag("exception", "ResourceAccessException").timer().count()).isEqualTo(1);
    }

    private boolean refund() {
        return gateway.refund(REFERENCE, REFUND_REFERENCE, 5495);
    }

    private void expectBoth(int status, String body, GatewayResult expected) {
        handler = exchange -> respond(exchange, status, body);
        assertThat(approve()).as("승인 %d %s", status, body).isEqualTo(expected);
        assertThat(gateway.find(REFERENCE)).as("조회 %d %s", status, body).isEqualTo(expected);
    }

    private GatewayResult approve() {
        return gateway.approve(REFERENCE, 5495, "tok_approve");
    }

    private static String payment(String status, int amount) {
        return """
                {"reference": "%s", "status": "%s", "amount": %d, "refundedAmount": 0}
                """.formatted(REFERENCE, status, amount);
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static HttpServer startServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.createContext("/", exchange -> handler.handle(exchange));
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** 앱 전체를 띄우지 않고 결제사 연동만 만든다. 다른 테스트가 찾아 쓰지 않도록 설정 애너테이션을 붙이지 않는다. */
    @Import(PaymentGatewayConfig.class)
    @ImportAutoConfiguration({HttpClientAutoConfiguration.class, ImperativeHttpClientAutoConfiguration.class,
            HttpServiceClientPropertiesAutoConfiguration.class, JacksonAutoConfiguration.class,
            HttpMessageConvertersAutoConfiguration.class, RestClientAutoConfiguration.class,
            HttpServiceClientAutoConfiguration.class, ObservationAutoConfiguration.class,
            MetricsAutoConfiguration.class, SimpleMetricsExportAutoConfiguration.class,
            RestClientObservationAutoConfiguration.class})
    static class GatewayOnly {
    }
}
