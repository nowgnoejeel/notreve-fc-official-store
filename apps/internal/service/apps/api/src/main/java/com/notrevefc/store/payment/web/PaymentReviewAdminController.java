package com.notrevefc.store.payment.web;

import java.time.Instant;

import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import com.notrevefc.store.member.LoginMember;
import com.notrevefc.store.payment.application.PaymentReviewService;
import com.notrevefc.store.payment.application.PaymentReviewService.ListedReview;
import com.notrevefc.store.payment.domain.Payment;
import com.notrevefc.store.payment.domain.PaymentReview;
import com.notrevefc.store.payment.domain.PaymentReviewType;
import com.notrevefc.store.payment.domain.RefundStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/payment-reviews")
class PaymentReviewAdminController {

    private final PaymentReviewService paymentReviewService;

    PaymentReviewAdminController(PaymentReviewService paymentReviewService) {
        this.paymentReviewService = paymentReviewService;
    }

    @GetMapping
    PageResponse<PaymentReviewResponse> list(@ParameterObject @Valid ReviewFilter filter,
            @ParameterObject @Valid PageQuery page) {
        return PageResponse.of(paymentReviewService.list(filter.resolved(), page), PaymentReviewResponse::from);
    }

    @PostMapping("/{id}/resolve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resolve(@AuthenticationPrincipal LoginMember admin, @PathVariable long id,
            @Valid @RequestBody ResolveReviewRequest request) {
        paymentReviewService.resolve(id, admin.id(), request.note());
    }

    @PostMapping("/{id}/retry-refund")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void retryRefund(@PathVariable long id) {
        paymentReviewService.retryRefund(id);
    }

    /** @param resolved 닫힌 항목을 볼지. 정하지 않으면 열린 항목을 본다. */
    record ReviewFilter(Boolean resolved) {

        ReviewFilter {
            resolved = resolved != null && resolved;
        }
    }

    record ResolveReviewRequest(
            @NotBlank(message = "Please enter a note.")
            @Size(max = 200, message = "Note must be 200 characters or fewer.")
            String note) {

        ResolveReviewRequest {
            note = note == null ? null : note.strip();
        }
    }

    /**
     * @param approvedAmount 승인되지 않았으면 {@code null}
     * @param refundStatus 환불하지 않으면 {@code null}
     * @param resolvedBy 열려 있거나 시스템이 닫았으면 {@code null}
     */
    record PaymentReviewResponse(long id, PaymentReviewType type, long orderId, int amount,
            @Nullable Integer approvedAmount, @Nullable RefundStatus refundStatus, Instant createdAt,
            @Nullable Instant resolvedAt, @Nullable Long resolvedBy, @Nullable String note) {

        private static PaymentReviewResponse from(ListedReview listed) {
            PaymentReview review = listed.review();
            Payment payment = listed.payment();
            return new PaymentReviewResponse(review.getId(), review.getType(), payment.getOrderId(),
                    payment.getAmount(), payment.getApprovedAmount(),
                    listed.refund() == null ? null : listed.refund().getStatus(), review.getCreatedAt(),
                    review.getResolvedAt(), review.getResolvedBy(), review.getNote());
        }
    }
}
