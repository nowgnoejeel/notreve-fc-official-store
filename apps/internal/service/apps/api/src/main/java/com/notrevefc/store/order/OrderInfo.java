package com.notrevefc.store.order;

import java.util.List;

/**
 * 다른 모듈에 알리는 주문 내용. 금액은 펜스 단위다.
 *
 * @param lines 장바구니에 담은 순서
 */
public record OrderInfo(long orderId, String orderNumber, long memberId, List<Line> lines, int shippingFee,
        int totalAmount) {

    /**
     * @param markingName 마킹하지 않으면 {@code null}. 번호도 같다.
     * @param badgeName 배지를 붙이지 않으면 {@code null}
     * @param amount 마킹과 배지를 포함한 금액에 수량을 곱한 값
     */
    public record Line(String productName, String size, String markingName, Integer markingNumber, String badgeName,
            int quantity, int amount) {
    }
}
