package com.notrevefc.store.inventory.domain;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 재고가 바뀐 이력. 저장한 뒤에는 고치지 않는다. */
@Entity
public class StockChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long variantId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private StockChangeType type;

    private int quantity;

    private int onHandAfter;

    private int reservedAfter;

    private String reason;

    private Long adminId;

    private Long orderId;

    private Instant createdAt;

    protected StockChange() {
    }

    /**
     * @param stock 수량을 바꾼 뒤의 재고
     * @param adminId 관리자가 직접 바꾸지 않았으면 {@code null}
     * @param orderId 주문 때문에 바뀐 것이 아니면 {@code null}
     */
    public StockChange(Stock stock, StockChangeType type, int quantity, String reason, Long adminId, Long orderId) {
        this.variantId = stock.getVariantId();
        this.type = type;
        this.quantity = quantity;
        this.onHandAfter = stock.level().onHand();
        this.reservedAfter = stock.level().reserved();
        this.reason = reason;
        this.adminId = adminId;
        this.orderId = orderId;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public StockChangeType getType() {
        return type;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getOnHandAfter() {
        return onHandAfter;
    }

    public int getReservedAfter() {
        return reservedAfter;
    }

    public String getReason() {
        return reason;
    }

    public Long getAdminId() {
        return adminId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
