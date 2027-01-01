package com.notrevefc.store.catalog.web;

import com.notrevefc.store.catalog.application.ProductStockService;
import com.notrevefc.store.catalog.application.ProductStockService.ListedStock;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.catalog.image.ImageStorage;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 상품 정보가 필요한 목록이라 재고 모듈이 아닌 여기에 둔다. */
@RestController
@RequestMapping("/api/admin/stocks")
class ProductStockAdminController {

    private final ProductStockService productStockService;

    ProductStockAdminController(ProductStockService productStockService) {
        this.productStockService = productStockService;
    }

    @GetMapping
    PageResponse<ListedStockResponse> list(@ParameterObject @Valid StockFilter filter,
            @ParameterObject @Valid PageQuery page) {
        return PageResponse.of(
                productStockService.list(filter.status(), filter.q(), filter.maxAvailable(), page),
                ListedStockResponse::from);
    }

    record StockFilter(
            ProductStatus status,

            @jakarta.validation.constraints.Size(max = 50, message = "Search must be 50 characters or fewer.")
            String q,

            @Min(value = 0, message = "Maximum available must be 0 or more.")
            @Max(value = 10_000, message = "Maximum available must be 10,000 or less.")
            Integer maxAvailable) {

        StockFilter {
            q = q == null || q.isBlank() ? null : q.strip();
        }
    }

    record ListedStockResponse(long variantId, Size size, long productId, String productName,
            @Nullable String imageUrl, ProductStatus productStatus, int onHand, int reserved, int available) {

        private static ListedStockResponse from(ListedStock stock) {
            return new ListedStockResponse(stock.variantId(), stock.size(), stock.productId(), stock.productName(),
                    stock.imageFileName() == null ? null : ImageStorage.urlOf(stock.imageFileName()),
                    stock.productStatus(), stock.level().onHand(), stock.level().reserved(),
                    stock.level().available());
        }
    }
}
