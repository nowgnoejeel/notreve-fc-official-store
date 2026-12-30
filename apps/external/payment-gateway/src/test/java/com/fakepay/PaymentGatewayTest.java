package com.fakepay;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class PaymentGatewayTest {

    private static final String SECRET = "test-secret";
    private static final int AMOUNT = 12495;
    private static final NotificationReceiver receiver = new NotificationReceiver();
    private static final JsonMapper json = JsonMapper.builder().build();
    private static final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
            "fakepay.notification-secret=" + SECRET,
            "fakepay.delay.median=10ms", "fakepay.delay.p99=10ms", "fakepay.delay.max=10ms",
            "fakepay.lost-response-hold=2s", "fakepay.late-approval-after=1s"
    })
    class 결제 {

        @LocalServerPort
        int port;

        @DynamicPropertySource
        static void 알림_주소(DynamicPropertyRegistry registry) {
            registry.add("fakepay.notification-url", receiver::url);
        }

        @Test
        void 승인하고_거절한다() throws Exception {
            for (String[] expected : new String[][] {
                    {"tok_approve", "APPROVED"}, {"tok_decline", "DECLINED"}, {"tok_none", "DECLINED"}}) {
                String reference = newReference();

                Response paid = pay(port, reference, expected[0]);

                assertThat(paid.status()).isEqualTo(200);
                assertThat(paid.text("reference")).isEqualTo(reference);
                assertThat(paid.text("status")).isEqualTo(expected[1]);
                assertThat(paid.number("amount")).isEqualTo(AMOUNT);
                assertThat(paid.number("refundedAmount")).isZero();
                assertThat(find(reference)).isEqualTo(paid);
            }
            assertThat(find(newReference()).status()).isEqualTo(404);
        }

        @Test
        void 잘못된_요청은_거절한다() throws Exception {
            for (String body : List.of("{}", paymentBody("", AMOUNT, "GBP"), paymentBody(newReference(), 0, "GBP"),
                    paymentBody(newReference(), AMOUNT, "USD"))) {
                assertThat(post(port, "/payments", body).status()).isEqualTo(400);
            }
        }

        @Test
        void 같은_결제를_다시_요청하면_처음_결과를_준다() throws Exception {
            String reference = newReference();

            List<Response> responses = concurrently(20, () -> pay(port, reference, "tok_approve"));

            assertThat(responses).allMatch(response -> response.status() == 200);
            // 다른 카드로 보내도 이미 끝난 결제는 바뀌지 않는다.
            assertThat(pay(port, reference, "tok_decline").text("status")).isEqualTo("APPROVED");
            waitUntil(() -> !receiver.of(reference).isEmpty());
            Thread.sleep(300);
            assertThat(receiver.of(reference)).hasSize(1);
        }

        @Test
        void 응답이_유실돼도_조회하면_승인되어_있다() throws Exception {
            String reference = newReference();
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                Future<Response> held = executor.submit(() -> pay(port, reference, "tok_response_lost"));

                waitUntil(() -> "APPROVED".equals(statusOf(reference)));

                assertThat(held.isDone()).isFalse();
                held.get();
            }
            assertThat(receiver.of(reference)).isEmpty();
        }

        @Test
        void 늦게_승인한다() throws Exception {
            String reference = newReference();
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                executor.submit(() -> pay(port, reference, "tok_late_approval"));

                waitUntil(() -> statusOf(reference) != null);
                assertThat(statusOf(reference)).isEqualTo("PROCESSING");
                assertThat(receiver.of(reference)).isEmpty();

                waitUntil(() -> !receiver.of(reference).isEmpty());
                assertThat(statusOf(reference)).isEqualTo("APPROVED");
            }
        }

        @Test
        void 금액이_다르게_승인한다() throws Exception {
            Response paid = pay(port, newReference(), "tok_amount_mismatch");

            assertThat(paid.text("status")).isEqualTo("APPROVED");
            assertThat(paid.number("amount")).isEqualTo(12595);
        }

        @Test
        void 알림에_서명한다() throws Exception {
            String reference = newReference();
            pay(port, reference, "tok_duplicate_notification");

            waitUntil(() -> receiver.of(reference).size() == 3);

            for (NotificationReceiver.Notification notification : receiver.of(reference)) {
                JsonNode body = json.readTree(notification.body());
                assertThat(body.get("reference").asString()).isEqualTo(reference);
                assertThat(body.get("status").asString()).isEqualTo("APPROVED");
                assertThat(body.get("amount").asInt()).isEqualTo(AMOUNT);
                String[] signature = notification.signature().split(",");
                String time = signature[0].substring("t=".length());
                assertThat(Long.parseLong(time)).isCloseTo(Instant.now().getEpochSecond(),
                        within(5L));
                assertThat(signature[1]).isEqualTo("v1=" + hmac(time + "." + notification.body()));
            }
        }

        @Test
        void 알림이_실패하면_다시_보낸다() throws Exception {
            String reference = newReference();
            receiver.failFirst(reference);

            pay(port, reference, "tok_decline");

            waitUntil(() -> receiver.of(reference).size() == 2);
        }

        @Test
        void 환불은_한_번만_한다() throws Exception {
            String reference = newReference();
            pay(port, reference, "tok_approve");
            String refundReference = newReference();

            List<Response> refunds = concurrently(10, () -> refund(reference, refundReference, 5000));

            assertThat(refunds).allSatisfy(refund -> {
                assertThat(refund.status()).isEqualTo(200);
                assertThat(refund.text("refundReference")).isEqualTo(refundReference);
                assertThat(refund.text("status")).isEqualTo("REFUNDED");
                assertThat(refund.number("amount")).isEqualTo(5000);
            });
            assertThat(find(reference).number("refundedAmount")).isEqualTo(5000);
            assertThat(refund(reference, newReference(), AMOUNT - 5000 + 1).status()).isEqualTo(409);
            assertThat(refund(reference, newReference(), AMOUNT - 5000).status()).isEqualTo(200);
        }

        @Test
        void 환불할_수_없는_결제는_거절한다() throws Exception {
            String declined = newReference();
            pay(port, declined, "tok_decline");
            String failing = newReference();
            pay(port, failing, "tok_refund_fail");

            assertThat(refund(declined, newReference(), 1).status()).isEqualTo(409);
            assertThat(refund(failing, newReference(), AMOUNT).status()).isEqualTo(502);
            assertThat(find(failing).number("refundedAmount")).isZero();
            assertThat(refund(newReference(), newReference(), 1).status()).isEqualTo(404);
        }

        private Response find(String reference) throws Exception {
            return send(HttpRequest.newBuilder(uri(port, "/payments/" + reference)).build());
        }

        /** 아직 기록이 없으면 {@code null}. */
        private String statusOf(String reference) {
            try {
                Response found = find(reference);
                return found.status() == 200 ? found.text("status") : null;
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        }

        private Response refund(String reference, String refundReference, int amount) throws Exception {
            return post(port, "/payments/" + reference + "/refunds",
                    "{\"refundReference\":\"%s\",\"amount\":%d}".formatted(refundReference, amount));
        }
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
            "fakepay.delay.median=3s", "fakepay.delay.p99=3s", "fakepay.delay.max=3s"
    })
    class 느린_결제 {

        @LocalServerPort
        int port;

        @DynamicPropertySource
        static void 알림_주소(DynamicPropertyRegistry registry) {
            registry.add("fakepay.notification-url", receiver::url);
        }

        /** 톰캣의 기본 스레드 200개를 붙잡는다면 15초가 걸린다. */
        @Test
        void 지연이_스레드를_점유하지_않는다() throws Exception {
            Instant start = Instant.now();

            List<Response> responses = concurrently(1000, () -> pay(port, newReference(), "tok_approve"));

            assertThat(responses).allMatch(response -> response.status() == 200);
            assertThat(Duration.between(start, Instant.now())).isBetween(Duration.ofSeconds(3),
                    Duration.ofSeconds(10));
        }
    }

    private static String newReference() {
        return UUID.randomUUID().toString();
    }

    private static Response pay(int port, String reference, String cardToken) throws Exception {
        return post(port, "/payments", """
                {"reference":"%s","amount":%d,"currency":"GBP","cardToken":"%s"}
                """.formatted(reference, AMOUNT, cardToken));
    }

    private static String paymentBody(String reference, int amount, String currency) {
        return "{\"reference\":\"%s\",\"amount\":%d,\"currency\":\"%s\",\"cardToken\":\"tok_approve\"}"
                .formatted(reference, amount, currency);
    }

    private static Response post(int port, String path, String body) throws Exception {
        return send(HttpRequest.newBuilder(uri(port, path)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build());
    }

    private static URI uri(int port, String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private static Response send(HttpRequest request) throws Exception {
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(),
                response.body().isEmpty() ? json.createObjectNode() : json.readTree(response.body()));
    }

    private static <T> List<T> concurrently(int times, Callable<T> task) throws Exception {
        List<T> results = new ArrayList<>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (Future<T> future : executor.invokeAll(Collections.nCopies(times, task))) {
                results.add(future.get());
            }
        }
        return results;
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        Instant deadline = Instant.now().plusSeconds(5);
        while (!condition.getAsBoolean()) {
            assertThat(Instant.now()).as("5초 안에 조건을 만족해야 한다").isBefore(deadline);
            Thread.sleep(20);
        }
    }

    private static String hmac(String content) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
    }

    private record Response(int status, JsonNode body) {

        String text(String field) {
            return body.get(field).asString();
        }

        int number(String field) {
            return body.get(field).asInt();
        }
    }
}
