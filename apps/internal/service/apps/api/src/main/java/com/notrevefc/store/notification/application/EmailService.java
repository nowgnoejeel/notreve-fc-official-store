package com.notrevefc.store.notification.application;

import java.time.Instant;
import java.util.List;

import com.notrevefc.store.notification.domain.Email;
import com.notrevefc.store.notification.domain.EmailRepository;
import com.notrevefc.store.notification.domain.EmailStatus;
import com.notrevefc.store.notification.domain.EmailType;
import com.notrevefc.store.notification.mail.EmailSender;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final Limit MAX_EMAILS = Limit.of(100);

    private final EmailRepository emails;
    private final EmailSender sender;
    private final TransactionTemplate transaction;
    private final MeterRegistry meters;

    EmailService(EmailRepository emails, EmailSender sender, TransactionTemplate transaction, MeterRegistry meters) {
        this.emails = emails;
        this.sender = sender;
        this.transaction = transaction;
        this.meters = meters;
    }

    /**
     * 보낼 메일을 저장한다. 주문이 되돌아가면 메일도 보내지 않도록 주문을 바꾼 트랜잭션에서 호출해야 한다.
     * 한 주문에 같은 종류를 두 번 저장할 수 없다.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void register(long orderId, EmailType type, String recipient, String subject, String body) {
        emails.save(new Email(orderId, type, recipient, subject, body));
    }

    public List<Long> findIdsToSend() {
        return emails.findIdsToSend(EmailStatus.PENDING, Instant.now(), MAX_EMAILS);
    }

    /**
     * 메일을 보내고 결과를 저장한다. 다른 서버가 먼저 시도했으면 아무것도 하지 않는다.
     * 보낸 뒤 결과를 저장하지 못하면 같은 메일을 다시 보낼 수 있다.
     */
    @Transactional(propagation = Propagation.NEVER)
    public void send(long emailId) {
        Email email = transaction.execute(status -> start(emailId));
        if (email == null) {
            return;
        }
        boolean sent = trySend(emailId, email);
        transaction.executeWithoutResult(status -> finish(emailId, sent));
    }

    /**
     * 겹친 작업이 같은 메일을 또 보내지 않고, 서버가 꺼져도 나중에 다시 시도하도록 다음 시각을 먼저 저장한다.
     *
     * @return 보낼 필요가 없으면 {@code null}
     */
    private Email start(long emailId) {
        Instant now = Instant.now();
        Email email = emails.findByIdForUpdate(emailId).orElseThrow();
        if (!email.isAttemptDue(now)) {
            return null;
        }
        if (!email.hasAttemptsLeft()) {
            // 마지막 시도의 결과를 저장하지 못했다.
            fail(emailId, email);
            return null;
        }
        email.startAttempt(now);
        return email;
    }

    private boolean trySend(long emailId, Email email) {
        Timer.Sample sample = Timer.start(meters);
        String outcome = "failure";
        try {
            sender.send(email.getRecipient(), email.getSubject(), email.getBody());
            outcome = "success";
            return true;
        } catch (RuntimeException exception) {
            // 예외 메시지에는 받는 주소가 들어 있을 수 있어 종류만 남긴다.
            log.warn("메일을 보내지 못했습니다: {}, {}", emailId, exception.getClass().getSimpleName());
            return false;
        } finally {
            sample.stop(meters.timer("store.emails.send", "outcome", outcome));
        }
    }

    private void finish(long emailId, boolean sent) {
        Email email = emails.findByIdForUpdate(emailId).orElseThrow();
        if (!email.isPending()) {
            return;
        }
        if (sent) {
            email.complete();
        } else if (!email.hasAttemptsLeft()) {
            fail(emailId, email);
        }
    }

    private static void fail(long emailId, Email email) {
        email.fail();
        log.error("메일을 더 보내지 않습니다: {}", emailId);
    }
}
