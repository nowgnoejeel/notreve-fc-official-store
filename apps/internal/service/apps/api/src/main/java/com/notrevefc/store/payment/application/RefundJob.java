package com.notrevefc.store.payment.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 등록된 환불을 결제사에 요청한다. 환불마다 상태를 다시 확인하므로 여러 서버에서 동시에 실행해도 된다. */
@Component
public class RefundJob {

    private static final Logger log = LoggerFactory.getLogger(RefundJob.class);

    private final RefundService refundService;

    RefundJob(RefundService refundService) {
        this.refundService = refundService;
    }

    /** 하나가 실패해도 나머지는 처리한다. 실패한 환불은 정해 둔 다음 시각에 다시 시도한다. */
    @Scheduled(cron = "${store.payments.refund-cron}")
    public void run() {
        for (long refundId : refundService.findIdsToAttempt()) {
            try {
                refundService.attempt(refundId);
            } catch (RuntimeException exception) {
                log.error("환불을 처리하지 못했습니다: {}", refundId, exception);
            }
        }
    }
}
