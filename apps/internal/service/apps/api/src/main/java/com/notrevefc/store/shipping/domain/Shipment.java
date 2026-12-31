package com.notrevefc.store.shipping.domain;

import java.time.Instant;

import com.notrevefc.store.shipping.ShipmentSummary;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** 주문 하나의 송장과 배송 시각. */
@Entity
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;

    private String carrier;

    private String trackingNumber;

    private Instant shippedAt;

    private Instant deliveredAt;

    protected Shipment() {
    }

    public Shipment(long orderId, String carrier, String trackingNumber) {
        this.orderId = orderId;
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
        this.shippedAt = Instant.now();
    }

    public void deliver() {
        if (deliveredAt != null) {
            throw new IllegalStateException("이미 배송이 끝났습니다: " + orderId);
        }
        deliveredAt = Instant.now();
    }

    public ShipmentSummary summary() {
        return new ShipmentSummary(carrier, trackingNumber, shippedAt, deliveredAt);
    }
}
