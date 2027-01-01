package com.notrevefc.store.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import com.notrevefc.store.Concurrently;
import com.notrevefc.store.IntegrationTest;
import com.notrevefc.store.StoreTables;
import com.notrevefc.store.TestEmailSender;
import com.notrevefc.store.TestEmailSender.SentEmail;
import com.notrevefc.store.notification.application.EmailJob;
import com.notrevefc.store.notification.application.EmailService;
import com.notrevefc.store.notification.domain.EmailType;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;

/** 저장한 메일을 빠짐없이, 가능한 한 한 번만 보내는지 확인한다. */
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class EmailTest {

    private static final String RECIPIENT = "fan@example.com";

    @LocalManagementPort
    int managementPort;

    @Autowired
    MeterRegistry meters;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TestEmailSender sender;

    @Autowired
    EmailService emailService;

    @Autowired
    EmailJob emailJob;

    @Autowired
    TransactionTemplate transaction;

    @BeforeEach
    void 비운다() {
        StoreTables.clear(jdbc);
        sender.reset();
    }

    @Test
    void 저장한_메일을_보낸다() {
        register(1);
        assertThat(sender.attempts()).isEmpty();
        assertThat(email(1)).containsEntry("status", "PENDING").containsEntry("attempts", 0)
                .containsEntry("sent_at", null);

        emailJob.run();
        emailJob.run();

        assertThat(sender.attempts()).containsExactly(new SentEmail(RECIPIENT, "제목 1", "본문 1\n두 번째 줄"));
        assertThat(email(1)).containsEntry("status", "SENT").containsEntry("attempts", 1)
                .containsEntry("next_attempt_at", null).doesNotContainEntry("sent_at", null);
    }

    @Test
    void 되돌린_트랜잭션의_메일은_보내지_않는다() {
        transaction.executeWithoutResult(status -> {
            emailService.register(1, EmailType.ORDER_PAID, RECIPIENT, "제목", "본문");
            status.setRollbackOnly();
        });
        assertThatThrownBy(() -> emailService.register(1, EmailType.ORDER_PAID, RECIPIENT, "제목", "본문"))
                .isInstanceOf(IllegalTransactionStateException.class);

        emailJob.run();

        assertThat(sender.attempts()).isEmpty();
    }

    @Test
    void 같은_주문의_같은_메일은_두_번_저장할_수_없다() {
        register(1);

        assertThatThrownBy(() -> register(1)).isInstanceOf(DataIntegrityViolationException.class);
        transaction.executeWithoutResult(
                status -> emailService.register(1, EmailType.ORDER_SHIPPED, RECIPIENT, "제목", "본문"));

        assertThat(jdbc.queryForObject("select count(*) from email", Integer.class)).isEqualTo(2);
    }

    @Test
    void 메일_서버가_복구되면_보낸다() {
        register(1);
        fail();
        emailJob.run();
        assertThat(email(1)).containsEntry("status", "PENDING").containsEntry("sent_at", null);

        sender.reset();
        emailJob.run();
        assertThat(sender.attempts()).isEmpty();
        passAttemptTime();
        emailJob.run();

        assertThat(sender.attempts()).hasSize(1);
        assertThat(email(1)).containsEntry("status", "SENT").containsEntry("attempts", 2);
    }

    @Test
    void 실패하면_간격을_늘려_다시_시도한다() {
        register(1);
        fail();

        int[] delays = {60, 5 * 60, 30 * 60, 2 * 3600, 6 * 3600, 12 * 3600};
        for (int i = 0; i < delays.length; i++) {
            Instant before = Instant.now();
            emailJob.run();
            emailJob.run();

            assertThat(sender.attempts()).hasSize(i + 1);
            assertThat(email(1)).containsEntry("status", "PENDING").containsEntry("attempts", i + 1);
            assertThat(nextAttemptAt()).isBetween(before.plusSeconds(delays[i]).minusMillis(1),
                    Instant.now().plusSeconds(delays[i]));
            passAttemptTime();
        }

        emailJob.run();
        assertThat(email(1)).containsEntry("status", "FAILED").containsEntry("attempts", 7)
                .containsEntry("next_attempt_at", null).containsEntry("sent_at", null);
        emailJob.run();
        assertThat(sender.attempts()).hasSize(7);
    }

    /** 마지막 시도 중에 서버가 꺼지면 결과를 저장하지 못한다. */
    @Test
    void 마지막_시도의_결과를_저장하지_못했으면_실패로_끝낸다() {
        register(1);
        jdbc.update("update email set attempts = 7");

        emailJob.run();

        assertThat(sender.attempts()).isEmpty();
        assertThat(email(1)).containsEntry("status", "FAILED").containsEntry("next_attempt_at", null);
    }

    @Test
    void 한_통이_실패해도_나머지를_보낸다() {
        register(1);
        register(2);
        jdbc.update("update email set next_attempt_at = next_attempt_at - interval 1 hour where order_id = 1");
        sender.onSend(email -> {
            if (email.subject().equals("제목 1")) {
                throw new IllegalStateException("예상하지 못한 오류");
            }
        });

        emailJob.run();

        assertThat(sender.attempts()).extracting(SentEmail::subject).containsExactly("제목 1", "제목 2");
        assertThat(email(1)).containsEntry("status", "PENDING");
        assertThat(email(2)).containsEntry("status", "SENT");
    }

    @Test
    void 발송_작업이_겹쳐도_한_번만_보낸다() throws Exception {
        for (int i = 1; i <= 20; i++) {
            register(i);

            Concurrently.call(2, () -> {
                emailJob.run();
                return 0;
            });

            assertThat(sender.attempts()).hasSize(i);
            assertThat(email(i)).containsEntry("status", "SENT").containsEntry("attempts", 1);
        }
    }

    @Test
    void 메일을_보내는_동안_트랜잭션이_없다() {
        AtomicBoolean inTransaction = new AtomicBoolean(true);
        sender.onSend(email -> inTransaction.set(TransactionSynchronizationManager.isActualTransactionActive()));
        register(1);

        emailJob.run();

        assertThat(inTransaction).isFalse();
    }

    @Test
    void 로그에_받는_주소를_남기지_않는다(CapturedOutput output) {
        register(1);
        fail();

        for (int i = 0; i < 7; i++) {
            emailJob.run();
            passAttemptTime();
        }

        long id = ((Number) email(1).get("id")).longValue();
        assertThat(email(1)).containsEntry("status", "FAILED");
        assertThat(output).contains("메일을 보내지 못했습니다: " + id + ", MailSendException")
                .contains("메일을 더 보내지 않습니다: " + id)
                .doesNotContain(RECIPIENT);
    }

    /** 메일 서버가 없는 테스트 환경에서도 정상이어야 한다. */
    @Test
    void 메일_서버가_꺼져도_상태_확인은_정상이다() {
        assertThat(RestClient.create("http://localhost:" + managementPort).get().uri("/actuator/health").retrieve()
                .body(String.class)).contains("\"status\":\"UP\"");
    }

    @Test
    void 메일_발송_시간을_성공과_실패로_나눠_잰다() {
        long succeeded = sendCount("success");
        long failed = sendCount("failure");
        register(1);
        fail();
        emailJob.run();
        sender.reset();
        passAttemptTime();
        emailJob.run();

        assertThat(sendCount("success")).isEqualTo(succeeded + 1);
        assertThat(sendCount("failure")).isEqualTo(failed + 1);
        assertThat(meters.get("store.emails.send").timers()).allSatisfy(timer ->
                assertThat(timer.getId().getTags()).extracting(Tag::getKey).containsExactly("outcome"));
    }

    private long sendCount(String outcome) {
        Timer timer = meters.find("store.emails.send").tag("outcome", outcome).timer();
        return timer == null ? 0 : timer.count();
    }

    private void register(long orderId) {
        transaction.executeWithoutResult(status -> emailService.register(orderId, EmailType.ORDER_PAID, RECIPIENT,
                "제목 " + orderId, "본문 " + orderId + "\n두 번째 줄"));
    }

    /** 실제 메일 예외처럼 메시지에 주소를 담는다. */
    private void fail() {
        sender.onSend(email -> {
            throw new MailSendException("Invalid Addresses: " + email.recipient());
        });
    }

    private void passAttemptTime() {
        jdbc.update("update email set next_attempt_at = created_at where next_attempt_at is not null");
    }

    private Instant nextAttemptAt() {
        return jdbc.queryForObject("select next_attempt_at from email", LocalDateTime.class)
                .toInstant(ZoneOffset.UTC);
    }

    private Map<String, Object> email(long orderId) {
        return jdbc.queryForMap("select * from email where order_id = ? and type = 'ORDER_PAID'", orderId);
    }
}
