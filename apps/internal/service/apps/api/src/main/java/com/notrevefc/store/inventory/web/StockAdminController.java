package com.notrevefc.store.inventory.web;

import java.time.Instant;

import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import com.notrevefc.store.inventory.StockLevel;
import com.notrevefc.store.inventory.application.StockService;
import com.notrevefc.store.inventory.domain.StockChange;
import com.notrevefc.store.inventory.domain.StockChangeType;
import com.notrevefc.store.member.LoginMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/stocks/{variantId}")
class StockAdminController {

    private final StockService stockService;

    StockAdminController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping("/receipts")
    StockResponse receive(@AuthenticationPrincipal LoginMember admin, @PathVariable long variantId,
            @Valid @RequestBody ReceiptRequest request) {
        return StockResponse.from(
                stockService.receive(variantId, request.quantity(), request.reason(), admin.id()));
    }

    @PostMapping("/adjustments")
    StockResponse adjust(@AuthenticationPrincipal LoginMember admin, @PathVariable long variantId,
            @Valid @RequestBody AdjustmentRequest request) {
        return StockResponse.from(
                stockService.adjust(variantId, request.quantity(), request.reason(), admin.id()));
    }

    @GetMapping("/changes")
    PageResponse<StockChangeResponse> changes(@PathVariable long variantId, @ParameterObject @Valid PageQuery page) {
        return PageResponse.of(stockService.changes(variantId, page), StockChangeResponse::from);
    }

    record ReceiptRequest(
            @NotNull(message = "수량을 입력해 주세요.")
            @Min(value = 1, message = "입고 수량은 1 이상으로 입력해 주세요.")
            @Max(value = 10_000, message = "입고 수량은 10000 이하로 입력해 주세요.")
            Integer quantity,

            @NotBlank(message = "사유를 입력해 주세요.")
            @Size(max = 200, message = "사유는 200자 이내로 입력해 주세요.")
            String reason) {

        ReceiptRequest {
            reason = strip(reason);
        }
    }

    record AdjustmentRequest(
            @NotNull(message = "수량을 입력해 주세요.")
            @NotZero(message = "늘리거나 줄일 수량을 입력해 주세요.")
            @Min(value = -10_000, message = "조정 수량은 -10000 이상으로 입력해 주세요.")
            @Max(value = 10_000, message = "조정 수량은 10000 이하로 입력해 주세요.")
            Integer quantity,

            @NotBlank(message = "사유를 입력해 주세요.")
            @Size(max = 200, message = "사유는 200자 이내로 입력해 주세요.")
            String reason) {

        AdjustmentRequest {
            reason = strip(reason);
        }
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    record StockResponse(int onHand, int reserved, int available) {

        private static StockResponse from(StockLevel level) {
            return new StockResponse(level.onHand(), level.reserved(), level.available());
        }
    }

    record StockChangeResponse(long id, StockChangeType type, int quantity, int onHandAfter, int reservedAfter,
            String reason, @Nullable Long adminId, @Nullable Long orderId, Instant createdAt) {

        private static StockChangeResponse from(StockChange change) {
            return new StockChangeResponse(change.getId(), change.getType(), change.getQuantity(),
                    change.getOnHandAfter(), change.getReservedAfter(), change.getReason(), change.getAdminId(),
                    change.getOrderId(), change.getCreatedAt());
        }
    }
}
