package com.notrevefc.store.payment.web;

import java.time.Instant;

import com.notrevefc.store.payment.application.PaymentService;
import com.notrevefc.store.payment.gateway.GatewayResult;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** 결제사가 보내는 결제 결과를 받는다. 로그인 대신 서명으로 확인한다. */
@RestController
class PaymentNotificationController {

    private final NotificationSignature signature;
    private final PaymentService paymentService;
    private final JsonMapper json;

    PaymentNotificationController(NotificationSignature signature, PaymentService paymentService, JsonMapper json) {
        this.signature = signature;
        this.paymentService = paymentService;
        this.json = json;
    }

    /** 반영하지 못하면 오류로 응답해 결제사가 다시 보내게 한다. 이미 처리한 알림은 성공으로 응답한다. */
    @PostMapping("/api/payments/notifications")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void receive(@RequestHeader(name = "Fakepay-Signature", required = false) String signatureHeader,
            @RequestBody byte[] body, HttpServletRequest request) {
        signature.verify(signatureHeader, body, Instant.now());
        Notification notification = parse(body, request);
        paymentService.applyNotification(notification.reference(),
                GatewayResult.of(notification.status(), notification.amount()));
    }

    private Notification parse(byte[] body, HttpServletRequest request) {
        try {
            return json.readValue(body, Notification.class);
        } catch (JacksonException exception) {
            throw new HttpMessageNotReadableException("알림을 해석할 수 없습니다.", exception,
                    new ServletServerHttpRequest(request));
        }
    }

    /** @param amount 펜스 단위 */
    private record Notification(String reference, String status, Integer amount) {
    }
}
