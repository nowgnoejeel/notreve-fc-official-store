package com.notrevefc.store.shipping.application;

import java.util.Optional;

import com.notrevefc.store.shipping.ShipmentSummary;
import com.notrevefc.store.shipping.domain.Shipment;
import com.notrevefc.store.shipping.domain.ShipmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 언제 발송하고 배송을 끝낼 수 있는지는 주문이 정하고, 여기서는 송장과 시각만 기록한다. */
@Service
public class ShipmentService {

    private final ShipmentRepository shipments;

    ShipmentService(ShipmentRepository shipments) {
        this.shipments = shipments;
    }

    @Transactional
    public void ship(long orderId, String carrier, String trackingNumber) {
        shipments.save(new Shipment(orderId, carrier, trackingNumber));
    }

    @Transactional
    public void deliver(long orderId) {
        shipments.findByOrderIdForUpdate(orderId).orElseThrow().deliver();
    }

    @Transactional(readOnly = true)
    public Optional<ShipmentSummary> find(long orderId) {
        return shipments.findByOrderId(orderId).map(Shipment::summary);
    }
}
