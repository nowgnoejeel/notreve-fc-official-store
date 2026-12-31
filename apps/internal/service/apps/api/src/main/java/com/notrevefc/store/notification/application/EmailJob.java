package com.notrevefc.store.notification.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 저장된 메일을 보낸다. 메일마다 상태를 다시 확인하므로 여러 서버에서 동시에 실행해도 된다. */
@Component
public class EmailJob {

    private static final Logger log = LoggerFactory.getLogger(EmailJob.class);

    private final EmailService emailService;

    EmailJob(EmailService emailService) {
        this.emailService = emailService;
    }

    /** 하나가 실패해도 나머지는 보낸다. 실패한 메일은 정해 둔 다음 시각에 다시 시도한다. */
    @Scheduled(cron = "${store.emails.send-cron}")
    public void run() {
        for (long emailId : emailService.findIdsToSend()) {
            try {
                emailService.send(emailId);
            } catch (RuntimeException exception) {
                log.error("메일 발송 결과를 저장하지 못했습니다: {}", emailId, exception);
            }
        }
    }
}
