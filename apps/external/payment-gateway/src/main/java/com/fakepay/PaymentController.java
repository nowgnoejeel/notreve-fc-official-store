package com.fakepay;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 요청마다 가상 스레드에서 실행되므로, 잠들어도 OS 스레드를 붙잡지 않는다. */
@RestController
@RequestMapping("/payments")
class PaymentController {

    private final PaymentStore payments;
    private final NotificationSender notifications;
    private final ResponseDelay delay;
    private final FakePayProperties properties;

    PaymentController(PaymentStore payments, NotificationSender notifications, ResponseDelay delay,
            FakePayProperties properties) {
        this.payments = payments;
        this.notifications = notifications;
        this.delay = delay;
        this.properties = properties;
    }

    /** 같은 번호로 다시 요청하면 새로 결제하지 않고 그 결제의 현재 상태를 응답한다. */
    @PostMapping
    PaymentResponse pay(@Valid @RequestBody PaymentRequest request) throws InterruptedException {
        TestCard card = TestCard.of(request.cardToken());
        boolean started = payments.start(Payment.processing(request.reference(), card, request.amount()));
        Thread.sleep(delay.next());
        if (started) {
            process(request.reference(), card);
        }
        return get(request.reference());
    }

    private void process(String reference, TestCard card) throws InterruptedException {
        if (card == TestCard.LATE_APPROVAL) {
            Thread.startVirtualThread(() -> completeLate(reference));
        } else {
            complete(reference);
        }
        if (card.holdsResponse()) {
            Thread.sleep(properties.lostResponseHold());
        }
    }

    private void completeLate(String reference) {
        try {
            Thread.sleep(properties.lateApprovalAfter());
            complete(reference);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void complete(String reference) {
        notifications.send(payments.complete(reference));
    }

    @GetMapping("/{reference}")
    PaymentResponse get(@PathVariable String reference) {
        return payments.find(reference).map(PaymentResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "결제를 찾을 수 없습니다."));
    }

    @PostMapping("/{reference}/refunds")
    RefundResponse refund(@PathVariable String reference, @Valid @RequestBody RefundRequest request)
            throws InterruptedException {
        Thread.sleep(delay.next());
        return new RefundResponse(request.refundReference(), "REFUNDED",
                payments.refund(reference, request.refundReference(), request.amount()));
    }

    /** @param amount 펜스 단위 */
    record PaymentRequest(@NotBlank String reference, @Positive int amount,
            @NotNull @Pattern(regexp = "GBP") String currency, @NotBlank String cardToken) {
    }

    record PaymentResponse(String reference, PaymentStatus status, int amount, int refundedAmount) {

        private static PaymentResponse from(Payment payment) {
            return new PaymentResponse(payment.reference(), payment.status(), payment.amount(),
                    payment.refundedAmount());
        }
    }

    record RefundRequest(@NotBlank String refundReference, @Positive int amount) {
    }

    record RefundResponse(String refundReference, String status, int amount) {
    }
}
