package com.notrevefc.store.order.web;

import java.time.Instant;
import java.util.List;

import com.notrevefc.store.member.AddressDetails;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderItem;
import com.notrevefc.store.order.domain.OrderStatus;
import org.jspecify.annotations.Nullable;

/** 주문 상세. */
record OrderResponse(String orderNumber, OrderStatus status, List<OrderItemResponse> items, int itemsAmount,
        int shippingFee, int totalAmount, AddressDetails address, Instant expiresAt, Instant createdAt) {

    static OrderResponse from(Order order) {
        return new OrderResponse(order.getOrderNumber(), order.getStatus(),
                order.getItems().stream().map(OrderItemResponse::from).toList(), order.getItemsAmount(),
                order.getShippingFee(), order.getTotalAmount(), order.getAddress(), order.getExpiresAt(),
                order.getCreatedAt());
    }

    /**
     * @param unitPrice 마킹과 배지를 뺀 판매가
     * @param marking 마킹하지 않으면 {@code null}
     * @param badge 배지를 붙이지 않으면 {@code null}
     */
    record OrderItemResponse(long productId, String productName, String size, int unitPrice,
            @Nullable OrderMarkingResponse marking, @Nullable OrderBadgeResponse badge, int quantity, int amount) {

        private static OrderItemResponse from(OrderItem item) {
            return new OrderItemResponse(item.getProductId(), item.getProductName(), item.getSize(),
                    item.getUnitPrice(),
                    item.isMarked() ? new OrderMarkingResponse(item.getMarkingName(), item.getMarkingNumber(),
                            item.getMarkingPrice()) : null,
                    item.hasBadge() ? new OrderBadgeResponse(item.getBadgeName(), item.getBadgePrice()) : null,
                    item.getQuantity(), item.getAmount());
        }
    }

    record OrderMarkingResponse(String name, int number, int price) {
    }

    /** @param name 장바구니에 담은 뒤 배지가 삭제됐으면 {@code null}. 주문한 뒤에는 항상 있다. */
    record OrderBadgeResponse(@Nullable String name, int price) {
    }
}
