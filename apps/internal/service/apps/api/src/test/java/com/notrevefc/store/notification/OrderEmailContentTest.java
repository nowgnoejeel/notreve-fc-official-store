package com.notrevefc.store.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.notrevefc.store.notification.application.OrderEmailContent;
import com.notrevefc.store.order.OrderCancelled;
import com.notrevefc.store.order.OrderInfo;
import com.notrevefc.store.order.OrderInfo.Line;
import com.notrevefc.store.order.OrderPaid;
import com.notrevefc.store.order.OrderShipped;
import org.junit.jupiter.api.Test;

class OrderEmailContentTest {

    private static final Line BOTH = new Line("2026-27 Home Replica Shirt", "M", "PICKFORD", 1,
            "Premier League Player", 1, 12000);

    @Test
    void 확정_메일을_만든다() {
        OrderEmailContent content = OrderEmailContent.of(new OrderPaid(order(12495, BOTH)));

        assertThat(content.subject()).isEqualTo("[Notreve FC] Your order is confirmed (261230-7K3M9QXA)");
        assertThat(content.body()).isEqualTo("""
                Thank you for your order.

                Order number: 261230-7K3M9QXA
                - 2026-27 Home Replica Shirt / M / PICKFORD 1 / Premier League Player / Qty 1 / £120.00
                Shipping: £4.95
                Total: £124.95
                """);
    }

    @Test
    void 마킹과_배지는_있는_것만_적는다() {
        OrderEmailContent content = OrderEmailContent.of(new OrderPaid(order(100500,
                new Line("홈 유니폼", "S", "O'NEIL", 9, null, 2, 5),
                new Line("홈 유니폼", "M", null, null, "Premier League Player", 1, 100000),
                new Line("트레이닝", "L", null, null, null, 3, 0))));

        assertThat(content.body()).contains("""
                - 홈 유니폼 / S / O'NEIL 9 / Qty 2 / £0.05
                - 홈 유니폼 / M / Premier League Player / Qty 1 / £1,000.00
                - 트레이닝 / L / Qty 3 / £0.00
                Shipping: £4.95
                Total: £1,005.00
                """);
    }

    @Test
    void 발송_메일을_만든다() {
        OrderEmailContent content = OrderEmailContent.of(
                new OrderShipped(order(12495, BOTH), "Royal Mail", "AB123456789GB"));

        assertThat(content.subject()).isEqualTo("[Notreve FC] Your order has been shipped (261230-7K3M9QXA)");
        assertThat(content.body()).isEqualTo("""
                Your order has been shipped.

                Order number: 261230-7K3M9QXA
                - 2026-27 Home Replica Shirt / M / PICKFORD 1 / Premier League Player / Qty 1
                Carrier: Royal Mail
                Tracking number: AB123456789GB
                """);
    }

    /** 승인 금액이 총액과 다를 수 있으므로 금액을 적지 않는다. */
    @Test
    void 취소_메일을_만든다() {
        OrderEmailContent content = OrderEmailContent.of(new OrderCancelled(order(12495, BOTH), "Damaged item"));

        assertThat(content.subject()).isEqualTo("[Notreve FC] Your order has been cancelled (261230-7K3M9QXA)");
        assertThat(content.body()).isEqualTo("""
                Your order has been cancelled.

                Order number: 261230-7K3M9QXA
                - 2026-27 Home Replica Shirt / M / PICKFORD 1 / Premier League Player / Qty 1
                Reason: Damaged item
                Your payment will be refunded in full to your original payment method.
                """);
    }

    private static OrderInfo order(int totalAmount, Line... lines) {
        return new OrderInfo(1, "261230-7K3M9QXA", 2, List.of(lines), 495, totalAmount);
    }
}
