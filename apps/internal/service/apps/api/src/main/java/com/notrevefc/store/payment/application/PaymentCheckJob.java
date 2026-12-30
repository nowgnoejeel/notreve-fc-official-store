package com.notrevefc.store.payment.application;

import java.util.List;
import java.util.function.LongConsumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 결과를 받지 못한 결제를 결제사에 조회한다. 결제마다 상태를 다시 확인하므로 여러 서버에서 동시에 실행해도 된다. */
@Component
public class PaymentCheckJob {

    private static final Logger log = LoggerFactory.getLogger(PaymentCheckJob.class);

    private final PaymentService paymentService;

    PaymentCheckJob(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** 결제사가 느려도 선점이 제때 풀리도록, 결제사를 부르지 않는 만료를 먼저 처리한다. */
    @Scheduled(cron = "${store.payments.check-cron}")
    public void run() {
        forEach(paymentService.findIdsToGiveUp(), paymentService::giveUp);
        forEach(paymentService.findIdsToCheck(), paymentService::check);
    }

    /** 하나가 실패해도 나머지는 처리한다. 실패한 결제는 다음에 다시 시도한다. */
    private static void forEach(List<Long> paymentIds, LongConsumer task) {
        for (long paymentId : paymentIds) {
            try {
                task.accept(paymentId);
            } catch (RuntimeException exception) {
                log.error("결제 결과를 확정하지 못했습니다: {}", paymentId, exception);
            }
        }
    }
}
