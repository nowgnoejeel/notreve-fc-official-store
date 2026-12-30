package com.fakepay;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param lostResponseHold 유실을 재현할 때 응답을 붙잡는 시간. 스토어의 제한 시간보다 길어야 한다.
 * @param lateApprovalAfter 늦은 승인을 재현할 때 승인하기까지의 시간
 */
@ConfigurationProperties("fakepay")
record FakePayProperties(URI notificationUrl, String notificationSecret, Delay delay, Duration lostResponseHold,
        Duration lateApprovalAfter) {

    /** 응답 지연의 분포. */
    record Delay(Duration median, Duration p99, Duration max) {
    }
}
