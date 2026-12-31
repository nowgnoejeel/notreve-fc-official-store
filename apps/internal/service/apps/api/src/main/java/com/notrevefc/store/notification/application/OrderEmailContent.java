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
        return create("Your order is confirmed", "Thank you for your order.", order, lines
                + "Shipping: " + pounds(order.shippingFee()) + "\n"
                + "Total: " + pounds(order.totalAmount()) + "\n");
    }

    public static OrderEmailContent of(OrderShipped event) {
        return create("Your order has been shipped", "Your order has been shipped.", event.order(),
                describeLines(event.order())
                + "Carrier: " + event.carrier() + "\n"
                + "Tracking number: " + event.trackingNumber() + "\n");
    }

    /** 승인 금액이 총액과 달라 취소됐을 수 있으므로 금액을 적지 않는다. */
    public static OrderEmailContent of(OrderCancelled event) {
        return create("Your order has been cancelled", "Your order has been cancelled.", event.order(),
                describeLines(event.order())
                + "Reason: " + event.reason() + "\n"
                + "Your payment will be refunded in full to your original payment method.\n");
    }

    private static OrderEmailContent create(String title, String greeting, OrderInfo order, String details) {
        return new OrderEmailContent("[Notreve FC] %s (%s)".formatted(title, order.orderNumber()),
                greeting + "\n\nOrder number: " + order.orderNumber() + "\n" + details);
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
        return text.append(" / Qty ").append(line.quantity()).toString();
    }

    private static String pounds(int pence) {
        return String.format(Locale.UK, "£%,d.%02d", pence / 100, pence % 100);
    }
}
