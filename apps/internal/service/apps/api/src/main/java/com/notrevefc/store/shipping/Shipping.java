package com.notrevefc.store.shipping;

import java.util.Optional;

import com.notrevefc.store.shipping.application.ShipmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 다른 모듈이 쓰는 배송 기능. */
@Service
public class Shipping {

    private final ShipmentService shipmentService;

    Shipping(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    /** 송장을 저장한다. 주문 상태를 바꾼 트랜잭션에서 호출해야 한다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void ship(long orderId, String carrier, String trackingNumber) {
        shipmentService.ship(orderId, carrier, trackingNumber);
    }

    /** 배송을 끝낸다. 주문 상태를 바꾼 트랜잭션에서 호출해야 한다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void deliver(long orderId) {
        shipmentService.deliver(orderId);
    }

    /** 발송하지 않은 주문이면 비어 있다. */
    public Optional<ShipmentSummary> find(long orderId) {
        return shipmentService.find(orderId);
    }
}
