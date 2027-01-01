package com.notrevefc.store;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/** 실제 MySQL 컨테이너를 띄우는 통합 테스트. 쿠키 같은 서버 설정도 적용되도록 내장 서버를 함께 띄운다. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                // 동시에 실행한 테스트끼리 파일이 섞이지 않게 한다.
                "store.images.directory=build/test-images/${random.uuid}",
                // 컴퓨터에 상품 사진이 있는지에 따라 결과가 달라지지 않게 한다.
                "store.sample-images.directory=../../../../../build/no-sample-images",
                // 주기적으로 실행하는 작업은 테스트에서 직접 실행한다.
                "store.orders.expiration-cron=-",
                "store.payments.check-cron=-",
                "store.payments.refund-cron=-",
                "store.emails.send-cron=-",
                // 동시에 뜬 테스트끼리 관리 포트가 겹치지 않게 한다.
                "management.server.port=0",
                // 메일은 대역이 받으므로 실제로 연결하지 않는다.
                "spring.mail.host=localhost",
                "store.payments.notification-secret=" + IntegrationTest.NOTIFICATION_SECRET
        })
@AutoConfigureMockMvc
@Import({MySqlTestConfiguration.class, TestLogin.class, TestCatalog.class, TestPaymentGateway.class,
        TestEmailSender.class})
public @interface IntegrationTest {

    String NOTIFICATION_SECRET = "test-notification-secret";
}
