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

    private static final Line BOTH = new Line("2026-27 홈 레플리카", "M", "PICKFORD", 1, "Premier League Player", 1,
            12000);

    @Test
    void 확정_메일을_만든다() {
        OrderEmailContent content = OrderEmailContent.of(new OrderPaid(order(12495, BOTH)));

        assertThat(content.subject()).isEqualTo("[Notreve FC] 주문이 확정되었습니다 (261230-7K3M9QXA)");
        assertThat(content.body()).isEqualTo("""
                주문해 주셔서 감사합니다.

                주문 번호: 261230-7K3M9QXA
                - 2026-27 홈 레플리카 / M / PICKFORD 1 / Premier League Player / 1개 / £120.00
                배송비: £4.95
                총액: £124.95
                """);
    }

    @Test
    void 마킹과_배지는_있는_것만_적는다() {
        OrderEmailContent content = OrderEmailContent.of(new OrderPaid(order(100500,
                new Line("홈 유니폼", "S", "O'NEIL", 9, null, 2, 5),
                new Line("홈 유니폼", "M", null, null, "Premier League Player", 1, 100000),
                new Line("트레이닝", "L", null, null, null, 3, 0))));

        assertThat(content.body()).contains("""
                - 홈 유니폼 / S / O'NEIL 9 / 2개 / £0.05
                - 홈 유니폼 / M / Premier League Player / 1개 / £1,000.00
                - 트레이닝 / L / 3개 / £0.00
                배송비: £4.95
                총액: £1,005.00
                """);
    }

    @Test
    void 발송_메일을_만든다() {
        OrderEmailContent content = OrderEmailContent.of(
                new OrderShipped(order(12495, BOTH), "Royal Mail", "AB123456789GB"));

        assertThat(content.subject()).isEqualTo("[Notreve FC] 상품을 발송했습니다 (261230-7K3M9QXA)");
        assertThat(content.body()).isEqualTo("""
                주문하신 상품을 발송했습니다.

                주문 번호: 261230-7K3M9QXA
                - 2026-27 홈 레플리카 / M / PICKFORD 1 / Premier League Player / 1개
                택배사: Royal Mail
                송장번호: AB123456789GB
                """);
    }

    /** 승인 금액이 총액과 다를 수 있으므로 금액을 적지 않는다. */
    @Test
    void 취소_메일을_만든다() {
        OrderEmailContent content = OrderEmailContent.of(new OrderCancelled(order(12495, BOTH), "상품 파손"));

        assertThat(content.subject()).isEqualTo("[Notreve FC] 주문이 취소되었습니다 (261230-7K3M9QXA)");
        assertThat(content.body()).isEqualTo("""
                주문이 취소되었습니다.

                주문 번호: 261230-7K3M9QXA
                - 2026-27 홈 레플리카 / M / PICKFORD 1 / Premier League Player / 1개
                취소 사유: 상품 파손
                결제하신 금액은 결제 수단으로 전액 환불됩니다.
                """);
    }

    private static OrderInfo order(int totalAmount, Line... lines) {
        return new OrderInfo(1, "261230-7K3M9QXA", 2, List.of(lines), 495, totalAmount);
    }
}
