package com.notrevefc.store.notification.application;

import java.util.Locale;
import java.util.stream.Collectors;

import com.notrevefc.store.order.OrderCancelled;
import com.notrevefc.store.order.OrderInfo;
import com.notrevefc.store.order.OrderPaid;
import com.notrevefc.store.order.OrderShipped;

/** 주문 메일의 제목과 본문. */
public record OrderEmailContent(String subject, String body) {

    public static OrderEmailContent of(OrderPaid event) {
        OrderInfo order = event.order();
        String lines = order.lines().stream()
                .map(line -> describe(line) + " / " + pounds(line.amount()) + "\n")
                .collect(Collectors.joining());
        return create("주문이 확정되었습니다", "주문해 주셔서 감사합니다.", order, lines
                + "배송비: " + pounds(order.shippingFee()) + "\n"
                + "총액: " + pounds(order.totalAmount()) + "\n");
    }

    public static OrderEmailContent of(OrderShipped event) {
        return create("상품을 발송했습니다", "주문하신 상품을 발송했습니다.", event.order(), describeLines(event.order())
                + "택배사: " + event.carrier() + "\n"
                + "송장번호: " + event.trackingNumber() + "\n");
    }

    /** 승인 금액이 총액과 달라 취소됐을 수 있으므로 금액을 적지 않는다. */
    public static OrderEmailContent of(OrderCancelled event) {
        return create("주문이 취소되었습니다", "주문이 취소되었습니다.", event.order(), describeLines(event.order())
                + "취소 사유: " + event.reason() + "\n"
                + "결제하신 금액은 결제 수단으로 전액 환불됩니다.\n");
    }

    private static OrderEmailContent create(String title, String greeting, OrderInfo order, String details) {
        return new OrderEmailContent("[Notreve FC] %s (%s)".formatted(title, order.orderNumber()),
                greeting + "\n\n주문 번호: " + order.orderNumber() + "\n" + details);
    }

    private static String describeLines(OrderInfo order) {
        return order.lines().stream().map(line -> describe(line) + "\n").collect(Collectors.joining());
    }

    private static String describe(OrderInfo.Line line) {
        StringBuilder text = new StringBuilder("- ").append(line.productName()).append(" / ").append(line.size());
        if (line.markingName() != null) {
            text.append(" / ").append(line.markingName()).append(' ').append(line.markingNumber());
        }
        if (line.badgeName() != null) {
            text.append(" / ").append(line.badgeName());
        }
        return text.append(" / ").append(line.quantity()).append("개").toString();
    }

    private static String pounds(int pence) {
        return String.format(Locale.UK, "£%,d.%02d", pence / 100, pence % 100);
    }
}
