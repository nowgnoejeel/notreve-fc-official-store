package com.notrevefc.store.payment.domain;

import java.time.Instant;

import com.notrevefc.store.common.BusinessException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 사람이 확인해야 하는 결제의 문제. 결제마다 종류별로 하나만 둔다. */
@Entity
public class PaymentReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long paymentId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private PaymentReviewType type;

    private Instant createdAt;

    private Instant resolvedAt;

    private Long resolvedBy;

    private String note;

    protected PaymentReview() {
    }

    public PaymentReview(long paymentId, PaymentReviewType type) {
        this.paymentId = paymentId;
        this.type = type;
        this.createdAt = Instant.now();
    }

    /** 문제가 풀려 시스템이 닫는다. 이미 닫혔으면 관리자가 남긴 기록을 그대로 둔다. */
    public void close() {
        if (resolvedAt == null) {
            resolvedAt = Instant.now();
        }
    }

    /** 관리자가 확인하고 닫는다. */
    public void resolve(long adminId, String note) {
        if (resolvedAt != null) {
            throw new BusinessException(PaymentErrorCode.PAYMENT_REVIEW_ALREADY_RESOLVED);
        }
        this.resolvedAt = Instant.now();
        this.resolvedBy = adminId;
        this.note = note;
    }

    /** 같은 문제가 다시 생겼다. */
    public void reopen() {
        resolvedAt = null;
        resolvedBy = null;
        note = null;
    }

    public Long getId() {
        return id;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public PaymentReviewType getType() {
        return type;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Long getResolvedBy() {
        return resolvedBy;
    }

    public String getNote() {
        return note;
    }
}
