package com.notrevefc.store.payment.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 주문 하나의 결제. 승인과 거절은 한 번 정해지면 바뀌지 않는다. */
@Entity
public class Payment {

    /** 이 시간이 지나도 결과를 모르면 더 기다리지 않는다. */
    public static final Duration MAX_WAIT = Duration.ofMinutes(30);

    /** 결제를 요청한 직후. 이때는 자주 조회하고, 결제사에 기록이 없어도 실패로 보지 않는다. */
    private static final Duration EARLY_PERIOD = Duration.ofMinutes(1);
    private static final Duration EARLY_CHECK_INTERVAL = Duration.ofSeconds(10);
    private static final Duration CHECK_INTERVAL = Duration.ofMinutes(1);

    /** 결과 불명이 된 뒤에는 뜸하게 조회하고, 이 시간이 지나면 알림만 기다린다. */
    private static final Duration UNKNOWN_CHECK_INTERVAL = Duration.ofMinutes(10);
    private static final Duration MAX_CHECK_PERIOD = Duration.ofHours(24);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;

    private Long memberId;

    private String reference;

    private int amount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private PaymentStatus status;

    private Integer approvedAmount;

    private Instant requestedAt;

    private Instant resolvedAt;

    private Instant nextCheckAt;

    protected Payment() {
    }

    /** @param amount 펜스 단위 */
    public Payment(long orderId, long memberId, int amount) {
        this.orderId = orderId;
        this.memberId = memberId;
        this.reference = UUID.randomUUID().toString();
        this.amount = amount;
        this.status = PaymentStatus.REQUESTED;
        // DB에 저장되는 단위로 맞춘다. 그대로 두면 저장할 때 반올림되어 조회 간격이 어긋난다.
        this.requestedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.nextCheckAt = requestedAt.plus(EARLY_CHECK_INTERVAL);
    }

    /** @param approvedAmount 실제로 승인된 금액. 요청한 금액과 다를 수 있다. */
    public void approve(int approvedAmount) {
        resolve(PaymentStatus.APPROVED);
        this.approvedAmount = approvedAmount;
    }

    public void decline() {
        resolve(PaymentStatus.DECLINED);
    }

    /** 결제사에 기록이 없어 실패로 끝낸다. */
    public void fail() {
        resolve(PaymentStatus.FAILED);
    }

    /** 결과를 모르는 채로 기다리기를 그만둔다. */
    public void giveUp(Instant now) {
        if (!isWaiting()) {
            throw new IllegalStateException("결과를 기다리는 결제가 아닙니다: " + reference);
        }
        status = PaymentStatus.UNKNOWN;
        scheduleNextCheck(now);
    }

    private void resolve(PaymentStatus result) {
        if (status == PaymentStatus.APPROVED || status == PaymentStatus.DECLINED) {
            throw new IllegalStateException("이미 결과가 정해진 결제입니다: " + reference);
        }
        status = result;
        resolvedAt = Instant.now();
        nextCheckAt = null;
    }

    /** 결제사의 결과를 기다리고 있는지. */
    public boolean isWaiting() {
        return status == PaymentStatus.REQUESTED;
    }

    public boolean isCheckDue(Instant now) {
        return nextCheckAt != null && !nextCheckAt.isAfter(now);
    }

    /** 조회가 늦어져도 간격이 밀리지 않도록 요청한 시각을 기준으로 다음 조회 시각을 정한다. 더 조회하지 않을 때면 비운다. */
    public void scheduleNextCheck(Instant now) {
        Duration interval = status == PaymentStatus.UNKNOWN ? UNKNOWN_CHECK_INTERVAL
                : isEarly(now) ? EARLY_CHECK_INTERVAL : CHECK_INTERVAL;
        long passed = Duration.between(requestedAt, now).dividedBy(interval);
        Instant next = requestedAt.plus(interval.multipliedBy(passed + 1));
        nextCheckAt = status == PaymentStatus.UNKNOWN && !next.isBefore(requestedAt.plus(MAX_CHECK_PERIOD))
                ? null : next;
    }

    /** 결과 불명인 채로 오래 지나 더 조회하지 않을 때인지. */
    public boolean isCheckOver(Instant now) {
        return status == PaymentStatus.UNKNOWN && !now.isBefore(requestedAt.plus(MAX_CHECK_PERIOD));
    }

    /** 결제 요청이 아직 결제사에 도착하지 않았을 수 있는 때인지. */
    public boolean isEarly(Instant now) {
        return now.isBefore(requestedAt.plus(EARLY_PERIOD));
    }

    public boolean isOverdue(Instant now) {
        return !now.isBefore(requestedAt.plus(MAX_WAIT));
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getReference() {
        return reference;
    }

    public int getAmount() {
        return amount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    /** 펜스 단위. 승인되지 않았으면 {@code null} */
    public Integer getApprovedAmount() {
        return approvedAmount;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    /** 펜스 단위. 승인되지 않은 결제면 예외를 던진다. */
    public int requireApprovedAmount() {
        if (status != PaymentStatus.APPROVED) {
            throw new IllegalStateException("승인된 결제가 아닙니다: " + reference);
        }
        return approvedAmount;
    }
}
