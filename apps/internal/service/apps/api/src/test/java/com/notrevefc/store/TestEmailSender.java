package com.notrevefc.store;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import com.notrevefc.store.notification.mail.EmailSender;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Primary;

/** 할 일을 정할 수 있는 메일 서버 대역. 정하지 않으면 모두 보낸 것으로 한다. */
@TestComponent
@Primary
public class TestEmailSender implements EmailSender {

    private final List<SentEmail> attempts = new CopyOnWriteArrayList<>();
    private volatile Consumer<SentEmail> handler;

    TestEmailSender() {
        reset();
    }

    public void reset() {
        attempts.clear();
        handler = email -> {
        };
    }

    /** 메일을 받으면 할 일을 정한다. 예외를 던지면 보내지 못한 것이 된다. */
    public void onSend(Consumer<SentEmail> handler) {
        this.handler = handler;
    }

    /** 지금까지 받은 발송 요청. 실패한 것도 포함한다. */
    public List<SentEmail> attempts() {
        return List.copyOf(attempts);
    }

    @Override
    public void send(String recipient, String subject, String body) {
        SentEmail email = new SentEmail(recipient, subject, body);
        attempts.add(email);
        handler.accept(email);
    }

    public record SentEmail(String recipient, String subject, String body) {
    }
}
