package com.notrevefc.store.catalog.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CatalogErrorCode implements ErrorCode {

    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다."),
    VARIANT_NOT_FOUND(HttpStatus.NOT_FOUND, "판매 중인 상품을 찾을 수 없습니다."),
    SIZE_DUPLICATED(HttpStatus.CONFLICT, "이미 등록된 사이즈입니다."),
    PRODUCT_STATUS_NOT_CHANGEABLE(HttpStatus.CONFLICT, "지금 상태에서는 선택한 상태로 바꿀 수 없습니다."),
    SALE_PRICE_INVALID(HttpStatus.BAD_REQUEST, "할인가는 정가보다 낮아야 합니다."),
    KIT_INFO_INVALID(HttpStatus.BAD_REQUEST, "시즌과 유니폼 종류는 유니폼 분류에만, 둘 다 입력해야 합니다."),
    MARKING_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "유니폼만 마킹할 수 있습니다."),
    MARKING_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "이름과 번호를 마킹할 수 없는 상품입니다."),
    PLAYER_NOT_FOUND(HttpStatus.NOT_FOUND, "선수를 찾을 수 없습니다."),
    PLAYER_NUMBER_DUPLICATED(HttpStatus.CONFLICT, "이미 등록된 번호입니다."),
    BADGE_NOT_FOUND(HttpStatus.NOT_FOUND, "배지를 찾을 수 없습니다."),
    BADGE_NAME_DUPLICATED(HttpStatus.CONFLICT, "이미 등록된 배지 이름입니다."),
    BADGE_IN_USE(HttpStatus.CONFLICT, "상품에 연결된 배지는 삭제할 수 없습니다."),
    BADGE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "배지는 유니폼에만 연결할 수 있습니다."),
    BADGE_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "이 상품에 붙일 수 없는 배지입니다."),
    BADGE_STILL_LINKED(HttpStatus.CONFLICT, "연결된 배지를 모두 해제한 뒤 유니폼 분류에서 빼 주세요."),
    IMAGE_INVALID(HttpStatus.BAD_REQUEST, "가로와 세로가 각각 4000픽셀 이하인 JPEG 또는 PNG 이미지를 올려 주세요."),
    IMAGE_ORDER_INVALID(HttpStatus.BAD_REQUEST, "상품의 모든 이미지를 한 번씩 넣어 순서를 정해 주세요."),
    IMAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "이미지를 찾을 수 없습니다."),
    IMAGE_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "이미지는 상품마다 8장까지 등록할 수 있습니다."),
    IMAGE_REQUIRED(HttpStatus.CONFLICT, "판매 중인 상품에는 이미지가 1장 이상 있어야 합니다.");

    private final HttpStatus status;
    private final String message;

    CatalogErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    @Override
    public HttpStatus status() {
        return status;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public String message() {
        return message;
    }
}
