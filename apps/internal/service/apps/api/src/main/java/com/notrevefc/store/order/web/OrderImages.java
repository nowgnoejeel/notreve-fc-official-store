package com.notrevefc.store.order.web;

import java.util.Map;

import com.notrevefc.store.catalog.Catalog;
import com.notrevefc.store.order.application.OrderQueryService.ListedOrder;
import com.notrevefc.store.order.domain.Order;
import com.notrevefc.store.order.domain.OrderItem;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

/** 주문에는 사진을 저장하지 않으므로, 응답할 때 상품의 현재 대표 사진을 한 번에 찾는다. */
@Component
class OrderImages {

    private final Catalog catalog;

    OrderImages(Catalog catalog) {
        this.catalog = catalog;
    }

    Map<Long, String> of(Order order) {
        return catalog.imageUrls(order.getItems().stream().map(OrderItem::getProductId).distinct().toList());
    }

    /** 목록에는 첫 상품의 사진만 보여준다. */
    Map<Long, String> of(Page<ListedOrder> orders) {
        return catalog.imageUrls(orders.stream().map(listed -> listed.items().firstProductId()).distinct().toList());
    }
}
