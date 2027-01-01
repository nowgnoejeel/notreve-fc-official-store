package com.notrevefc.store.catalog.domain;

import com.notrevefc.store.common.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CatalogErrorCode implements ErrorCode {

    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "Product not found."),
    VARIANT_NOT_FOUND(HttpStatus.NOT_FOUND, "This product is not on sale."),
    SIZE_DUPLICATED(HttpStatus.CONFLICT, "This size already exists."),
    PRODUCT_STATUS_NOT_CHANGEABLE(HttpStatus.CONFLICT, "The product cannot be changed to the selected status."),
    SALE_PRICE_INVALID(HttpStatus.BAD_REQUEST, "The sale price must be lower than the regular price."),
    CLEARANCE_SALE_PRICE_REQUIRED(HttpStatus.BAD_REQUEST, "Clearance products must have a sale price."),
    KIT_INFO_INVALID(HttpStatus.BAD_REQUEST,
            "Season and kit type are both required for kit products, and not allowed for others."),
    MARKING_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "Only kit shirts can be customised."),
    MARKING_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "A name and number cannot be added to this product."),
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "Category not found."),
    CATEGORY_NAME_DUPLICATED(HttpStatus.CONFLICT, "This group already has a category with this name."),
    CATEGORY_IN_USE(HttpStatus.CONFLICT, "Categories with products cannot be deleted."),
    CATEGORY_ORDER_INVALID(HttpStatus.BAD_REQUEST, "Please include every category in the group exactly once."),
    PLAYER_NOT_FOUND(HttpStatus.NOT_FOUND, "Player not found."),
    PLAYER_NUMBER_DUPLICATED(HttpStatus.CONFLICT, "This number is already taken."),
    BADGE_NOT_FOUND(HttpStatus.NOT_FOUND, "Badge not found."),
    BADGE_NAME_DUPLICATED(HttpStatus.CONFLICT, "A badge with this name already exists."),
    BADGE_IN_USE(HttpStatus.CONFLICT, "Badges linked to products cannot be deleted."),
    BADGE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "Badges can only be linked to kit shirts."),
    BADGE_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "This badge is not available for this product."),
    BADGE_STILL_LINKED(HttpStatus.CONFLICT,
            "Please unlink all badges before moving the product out of kit shirts."),
    IMAGE_INVALID(HttpStatus.BAD_REQUEST, "Please upload a JPEG or PNG image no larger than 4000 x 4000 pixels."),
    IMAGE_ORDER_INVALID(HttpStatus.BAD_REQUEST, "Please include every product image exactly once."),
    IMAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "Image not found."),
    IMAGE_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "A product can have up to 8 images."),
    IMAGE_REQUIRED(HttpStatus.CONFLICT, "Products on sale must have at least one image.");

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
