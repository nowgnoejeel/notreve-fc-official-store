package com.notrevefc.store.notification.mail;

import org.springframework.mail.MailException;

/** 메일을 보내는 외부 연동. */
public interface EmailSender {

    /** @throws MailException 메일 서버가 받지 않았거나 받았는지 알 수 없을 때 */
    void send(String recipient, String subject, String body);
}
