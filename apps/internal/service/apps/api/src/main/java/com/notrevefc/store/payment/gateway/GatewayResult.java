package com.notrevefc.store.payment.gateway;

/** 결제사가 알려준 결제 결과. */
public sealed interface GatewayResult {

    /** @param amount 실제로 승인된 금액. 요청한 금액과 다를 수 있다. */
    record Approved(int amount) implements GatewayResult {
    }

    record Declined() implements GatewayResult {
    }

    /** 결제사에 기록이 없다. */
    record NotFound() implements GatewayResult {
    }

    /** 응답이 없거나 처리 중이라 아직 결과를 모른다. 실패로 다루면 안 된다. */
    record Unknown() implements GatewayResult {
    }
}
