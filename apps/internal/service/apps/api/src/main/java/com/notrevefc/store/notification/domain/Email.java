package com.notrevefc.store.notification.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 주문 때문에 보낼 메일 한 통. 주문이 나중에 바뀌어도 저장한 내용 그대로 보낸다. */
@Entity
public class Email {

    /** 시도한 뒤 다음 시도까지의 간격. 마지막 값은 일곱 번째 시도의 결과를 저장하지 못했을 때 정리할 시각이다. */
    private static final List<Duration> RETRY_DELAYS = List.of(Duration.ofMinutes(1), Duration.ofMinutes(5),
            Duration.ofMinutes(30), Duration.ofHours(2), Duration.ofHours(6), Duration.ofHours(12),
            Duration.ofMinutes(1));
    private static final int MAX_ATTEMPTS = RETRY_DELAYS.size();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private EmailType type;

    private String recipient;

    private String subject;

    @Column(columnDefinition = "text")
    private String body;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private EmailStatus status;

    private int attempts;

    private Instant nextAttemptAt;

    private Instant createdAt;

    private Instant sentAt;

    protected Email() {
    }

    public Email(long orderId, EmailType type, String recipient, String subject, String body) {
        this.orderId = orderId;
        this.type = type;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.status = EmailStatus.PENDING;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.nextAttemptAt = createdAt;
    }

    public boolean isAttemptDue(Instant now) {
        return isPending() && !nextAttemptAt.isAfter(now);
    }

    public boolean hasAttemptsLeft() {
        return attempts < MAX_ATTEMPTS;
    }

    /** 보내기 전에 시도 횟수를 늘리고 다음 시각을 정한다. */
    public void startAttempt(Instant now) {
        requirePending();
        nextAttemptAt = now.plus(RETRY_DELAYS.get(attempts));
        attempts++;
    }

    public void complete() {
        requirePending();
        status = EmailStatus.SENT;
        sentAt = Instant.now();
        nextAttemptAt = null;
    }

    /** 더 시도하지 않는다. */
    public void fail() {
        requirePending();
        status = EmailStatus.FAILED;
        nextAttemptAt = null;
    }

    private void requirePending() {
        if (!isPending()) {
            throw new IllegalStateException("보낼 메일이 아닙니다: " + id);
        }
    }

    public boolean isPending() {
        return status == EmailStatus.PENDING;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }
}
