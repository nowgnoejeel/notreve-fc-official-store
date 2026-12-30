package com.fakepay;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** 결제 결과를 스토어에 알린다. 받지 못하면 간격을 늘려 다시 보낸다. */
@Component
class NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(NotificationSender.class);
    private static final String ALGORITHM = "HmacSHA256";
    private static final List<Duration> RETRY_DELAYS =
            List.of(Duration.ofSeconds(1), Duration.ofSeconds(5), Duration.ofSeconds(30));

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
    private final FakePayProperties properties;
    private final JsonMapper json;

    NotificationSender(FakePayProperties properties, JsonMapper json) {
        this.properties = properties;
        this.json = json;
    }

    /** 기다리지 않고 바로 끝난다. 카드에 따라 같은 알림을 여러 번 보낸다. */
    void send(Payment payment) {
        String body = json.writeValueAsString(
                new Notification(payment.reference(), payment.status(), payment.amount()));
        for (int i = 0; i < payment.card().notifications(); i++) {
            Thread.startVirtualThread(() -> sendUntilReceived(payment.reference(), body));
        }
    }

    private void sendUntilReceived(String reference, String body) {
        try {
            for (Duration retryDelay : RETRY_DELAYS) {
                if (sendOnce(body)) {
                    return;
                }
                Thread.sleep(retryDelay);
            }
            if (!sendOnce(body)) {
                log.warn("알림을 보내지 못했습니다: {}", reference);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean sendOnce(String body) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(properties.notificationUrl())
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Fakepay-Signature", signature(body))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() / 100 == 2;
        } catch (IOException exception) {
            return false;
        }
    }

    /** 옛 알림을 다시 보내는 공격을 막도록 보내는 시각도 서명한다. */
    private String signature(String body) {
        long time = Instant.now().getEpochSecond();
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(properties.notificationSecret().getBytes(StandardCharsets.UTF_8), ALGORITHM));
            byte[] hash = mac.doFinal((time + "." + body).getBytes(StandardCharsets.UTF_8));
            return "t=" + time + ",v1=" + HexFormat.of().formatHex(hash);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record Notification(String reference, PaymentStatus status, int amount) {
    }
}
