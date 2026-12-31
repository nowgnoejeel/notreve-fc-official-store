package com.notrevefc.store.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.function.Consumer;

import com.jayway.jsonpath.JsonPath;
import com.notrevefc.store.notification.mail.EmailSender;
import com.notrevefc.store.notification.mail.SmtpEmailSender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.MailException;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

/** {@code application.yaml}의 설정으로 실제 SMTP 서버에 보낸다. */
class SmtpEmailSenderTest {

    @Test
    void SMTP로_한글_메일을_보낸다() {
        try (GenericContainer<?> mailpit = new GenericContainer<>("axllent/mailpit:v1.35.1")
                .withExposedPorts(1025, 8025).waitingFor(Wait.forHttp("/readyz").forPort(8025))) {
            mailpit.start();
            withSender(mailpit.getHost(), mailpit.getMappedPort(1025), sender -> sender.send("fan@example.com",
                    "[Notreve FC] 주문이 확정되었습니다", "주문해 주셔서 감사합니다.\n총액: £124.95"));

            RestClient api = RestClient.create("http://" + mailpit.getHost() + ":" + mailpit.getMappedPort(8025));
            String messages = api.get().uri("/api/v1/messages").retrieve().body(String.class);
            assertThat(JsonPath.<Integer>read(messages, "$.total")).isEqualTo(1);
            assertThat(JsonPath.<String>read(messages, "$.messages[0].From.Name")).isEqualTo("Notreve FC Store");
            assertThat(JsonPath.<String>read(messages, "$.messages[0].From.Address"))
                    .isEqualTo("no-reply@notrevefc.local");
            assertThat(JsonPath.<String>read(messages, "$.messages[0].To[0].Address")).isEqualTo("fan@example.com");
            assertThat(JsonPath.<String>read(messages, "$.messages[0].Subject"))
                    .isEqualTo("[Notreve FC] 주문이 확정되었습니다");
            String message = api.get().uri("/api/v1/message/latest").retrieve().body(String.class);
            assertThat(JsonPath.<String>read(message, "$.Text").replace("\r\n", "\n").strip())
                    .isEqualTo("주문해 주셔서 감사합니다.\n총액: £124.95");
        }
    }

    /** 응답이 없는 메일 서버 때문에 다른 메일까지 끝없이 밀리지 않게 한다. */
    @Test
    @Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void 응답하지_않는_서버는_5초_뒤_포기한다() throws Exception {
        try (ServerSocket silent = new ServerSocket(0, 10, InetAddress.getLoopbackAddress())) {
            long start = System.nanoTime();

            withSender(silent.getInetAddress().getHostAddress(), silent.getLocalPort(),
                    sender -> assertThatThrownBy(() -> sender.send("fan@example.com", "제목", "본문"))
                            .isInstanceOf(MailException.class));

            assertThat(Duration.ofNanos(System.nanoTime() - start)).isBetween(Duration.ofSeconds(4),
                    Duration.ofSeconds(10));
        }
    }

    private static void withSender(String host, int port, Consumer<EmailSender> test) {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
                .withUserConfiguration(SmtpEmailSender.class)
                .withPropertyValues("spring.mail.host=" + host, "spring.mail.port=" + port)
                .run(context -> test.accept(context.getBean(EmailSender.class)));
    }
}
