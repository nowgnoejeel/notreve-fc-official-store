package com.notrevefc.store.payment.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.notrevefc.store.common.BusinessException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 결제 하나의 전액 환불. */
@Entity
@Table(name = "payment_refund")
public class Refund {

    /** 시도한 뒤 다음 시도까지의 간격. 마지막 값은 다섯 번째 시도의 결과를 저장하지 못했을 때 정리할 시각이다. */
    private static final List<Duration> RETRY_DELAYS = List.of(Duration.ofMinutes(1), Duration.ofMinutes(5),
            Duration.ofMinutes(30), Duration.ofHours(2), Duration.ofMinutes(1));
    private static final int MAX_ATTEMPTS = RETRY_DELAYS.size();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long paymentId;

    private String reference;

    private int amount;

    private String reason;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private RefundStatus status;

    private int attempts;

    private Instant nextAttemptAt;

    private Instant createdAt;

    private Instant completedAt;

    protected Refund() {
    }

    /** @param amount 펜스 단위 */
    public Refund(long paymentId, int amount, String reason) {
        this.paymentId = paymentId;
        this.reference = UUID.randomUUID().toString();
        this.amount = amount;
        this.reason = reason;
        this.status = RefundStatus.PENDING;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.nextAttemptAt = createdAt;
    }

    public boolean isAttemptDue(Instant now) {
        return isPending() && !nextAttemptAt.isAfter(now);
    }

    public boolean hasAttemptsLeft() {
        return attempts < MAX_ATTEMPTS;
    }

    /** 결제사에 요청하기 전에 시도 횟수를 늘리고 다음 시각을 정한다. */
    public void startAttempt(Instant now) {
        requirePending();
        nextAttemptAt = now.plus(RETRY_DELAYS.get(attempts));
        attempts++;
    }

    public void complete() {
        requirePending();
        status = RefundStatus.COMPLETED;
        completedAt = Instant.now();
        nextAttemptAt = null;
    }

    /** 더 시도하지 않는다. */
    public void fail() {
        requirePending();
        status = RefundStatus.FAILED;
        nextAttemptAt = null;
    }

    /** 실패로 끝난 환불을 처음부터 다시 시도한다. 이미 환불됐더라도 두 번 환불되지 않도록 환불 번호는 바꾸지 않는다. */
    public void retry() {
        if (status != RefundStatus.FAILED) {
            throw new BusinessException(PaymentErrorCode.REFUND_NOT_RETRYABLE);
        }
        status = RefundStatus.PENDING;
        attempts = 0;
        nextAttemptAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    private void requirePending() {
        if (!isPending()) {
            throw new IllegalStateException("진행 중인 환불이 아닙니다: " + reference);
        }
    }

    public boolean isPending() {
        return status == RefundStatus.PENDING;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public String getReference() {
        return reference;
    }

    public int getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }

    public RefundStatus getStatus() {
        return status;
    }
}
