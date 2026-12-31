package com.notrevefc.store;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

public final class StoreTables {

    private StoreTables() {
    }

    /** 외래 키 순서에 맞춰 메일, 배송, 결제, 주문, 장바구니, 상품, 재고를 모두 비운다. */
    public static void clear(JdbcTemplate jdbc) {
        for (String table : List.of("email", "shipment", "payment_review", "payment_refund", "payment",
                "order_status_change", "order_item", "orders", "cart_item", "cart", "stock_change", "stock",
                "product_image", "product_badge", "badge", "player", "product_variant", "product_category",
                "product")) {
            jdbc.update("delete from " + table);
        }
    }

    /** 판매할 수 있도록 이미지를 하나 연결한다. 파일은 만들지 않는다. */
    public static void addImage(JdbcTemplate jdbc, long productId) {
        jdbc.update("insert into product_image (product_id, file_name, sort_order) values (?, ?, 0)",
                productId, "test-" + productId + ".png");
    }
}
