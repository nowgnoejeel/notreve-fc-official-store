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

/** 주문 하나의 결제. 결과는 한 번만 정해진다. */
@Entity
public class Payment {

    private static final Duration FIRST_CHECK_DELAY = Duration.ofSeconds(10);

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
        this.nextCheckAt = requestedAt.plus(FIRST_CHECK_DELAY);
    }

    public void approve(int approvedAmount) {
        if (approvedAmount != amount) {
            throw new IllegalStateException(
                    "승인 금액이 다릅니다: %s, 요청 %d, 승인 %d".formatted(reference, amount, approvedAmount));
        }
        resolve(PaymentStatus.APPROVED);
        this.approvedAmount = approvedAmount;
    }

    public void decline() {
        resolve(PaymentStatus.DECLINED);
    }

    private void resolve(PaymentStatus result) {
        if (isResolved()) {
            throw new IllegalStateException("이미 결과가 정해진 결제입니다: " + reference);
        }
        status = result;
        resolvedAt = Instant.now();
        nextCheckAt = null;
    }

    public boolean isResolved() {
        return status != PaymentStatus.REQUESTED;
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
}
