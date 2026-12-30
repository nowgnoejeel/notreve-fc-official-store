package com.notrevefc.store.order.application;

import java.time.Instant;

import com.notrevefc.store.order.domain.OrderRepository;
import com.notrevefc.store.order.domain.OrderStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 결제 시간이 지난 주문을 만료시킨다. 주문마다 상태를 다시 확인하므로 여러 서버에서 동시에 실행해도 된다. */
@Component
public class OrderExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(OrderExpirationJob.class);
    private static final Limit MAX_ORDERS = Limit.of(1000);

    private final OrderRepository orders;
    private final OrderReleaseService orderReleaseService;

    OrderExpirationJob(OrderRepository orders, OrderReleaseService orderReleaseService) {
        this.orders = orders;
        this.orderReleaseService = orderReleaseService;
    }

    /** 주문마다 트랜잭션을 나눠, 하나가 실패해도 나머지는 만료시킨다. 실패한 주문은 다음 실행 때 다시 시도한다. */
    @Scheduled(cron = "${store.orders.expiration-cron}")
    public void run() {
        Instant now = Instant.now();
        for (long orderId : orders.findIdsToExpire(OrderStatus.PENDING_PAYMENT, now, MAX_ORDERS)) {
            try {
                orderReleaseService.expire(orderId, now);
            } catch (RuntimeException exception) {
                log.error("주문을 만료시키지 못했습니다: {}", orderId, exception);
            }
        }
    }
}
