package com.notrevefc.store.payment.web;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.payment.domain.PaymentErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 결제사가 보낸 알림인지 확인한다. 서명은 {@code t=<epoch 초>,v1=<hex>} 형식이다. */
@Component
public class NotificationSignature {

    private static final String ALGORITHM = "HmacSHA256";
    private static final Pattern FORMAT = Pattern.compile("t=([0-9]{1,12}),v1=([0-9a-f]{64})");
    /** 가로챈 옛 알림을 다시 보내지 못하게 한다. */
    private static final Duration MAX_AGE = Duration.ofMinutes(5);

    private final SecretKeySpec key;

    public NotificationSignature(@Value("${store.payments.notification-secret}") String secret) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    /**
     * @param header 없으면 {@code null}
     * @param body 받은 그대로의 본문. 해석했다가 다시 만들면 서명이 달라질 수 있다.
     */
    public void verify(String header, byte[] body, Instant now) {
        Matcher matcher = FORMAT.matcher(header == null ? "" : header);
        if (!matcher.matches()) {
            throw invalid();
        }
        String time = matcher.group(1);
        byte[] received = HexFormat.of().parseHex(matcher.group(2));
        // 비교에 걸린 시간으로 서명을 짐작할 수 없게 한다.
        if (!MessageDigest.isEqual(sign(time, body), received)) {
            throw invalid();
        }
        if (Instant.ofEpochSecond(Long.parseLong(time)).plus(MAX_AGE).isBefore(now)) {
            throw invalid();
        }
    }

    private byte[] sign(String time, byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            mac.update((time + ".").getBytes(StandardCharsets.UTF_8));
            return mac.doFinal(body);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static BusinessException invalid() {
        return new BusinessException(PaymentErrorCode.INVALID_SIGNATURE);
    }
}
