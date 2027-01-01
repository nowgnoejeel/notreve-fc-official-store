package com.notrevefc.store.catalog.web;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.application.ProductAdminService.AdminListedProduct;
import com.notrevefc.store.catalog.application.ProductAdminService.AdminProduct;
import com.notrevefc.store.catalog.application.ProductAdminService.AdminVariant;
import com.notrevefc.store.catalog.application.ProductImageService;
import com.notrevefc.store.catalog.domain.Audience;
import com.notrevefc.store.catalog.domain.Badge;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductImage;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.catalog.image.ImageStorage;
import com.notrevefc.store.catalog.web.CategoryAdminController.AdminCategoryResponse;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.groups.Default;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/products")
class ProductAdminController {

    private final ProductAdminService productAdminService;
    private final ProductImageService productImageService;

    ProductAdminController(ProductAdminService productAdminService, ProductImageService productImageService) {
        this.productAdminService = productAdminService;
        this.productImageService = productImageService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AdminProductResponse create(
            @Validated({Default.class, OnCreate.class}) @RequestBody ProductRequest request) {
        return response(productAdminService.create(request.toDetails(), request.sizes()));
    }

    @GetMapping
    PageResponse<ProductSummaryResponse> list(@ParameterObject @Valid ProductFilter filter,
            @ParameterObject @Valid PageQuery page) {
        return PageResponse.of(productAdminService.list(filter.status(), filter.q(), page),
                ProductSummaryResponse::from);
    }

    @GetMapping("/{id}")
    AdminProductResponse get(@PathVariable long id) {
        return response(id);
    }

    @PutMapping("/{id}")
    AdminProductResponse change(@PathVariable long id,
            @Validated({Default.class, OnChange.class}) @RequestBody ProductRequest request) {
        productAdminService.change(id, request.toDetails());
        return response(id);
    }

    @PostMapping("/{id}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    AdminProductResponse addSize(@PathVariable long id, @Valid @RequestBody SizeRequest request) {
        productAdminService.addSize(id, request.size());
        return response(id);
    }

    @PutMapping("/{id}/status")
    AdminProductResponse changeStatus(@PathVariable long id, @Valid @RequestBody StatusRequest request) {
        productAdminService.changeStatus(id, request.status());
        return response(id);
    }

    @PutMapping("/{id}/badges")
    AdminProductResponse changeBadges(@PathVariable long id, @Valid @RequestBody BadgesRequest request) {
        productAdminService.changeBadges(id, request.badgeIds());
        return response(id);
    }

    @PostMapping(path = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    ImageResponse addImage(@PathVariable long id, @RequestParam MultipartFile file) throws IOException {
        return ImageResponse.from(productImageService.add(id, file.getBytes()));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteImage(@PathVariable long id, @PathVariable long imageId) {
        productImageService.delete(id, imageId);
    }

    @PutMapping("/{id}/images/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeImageOrder(@PathVariable long id, @Valid @RequestBody ImageOrderRequest request) {
        productImageService.changeOrder(id, request.imageIds());
    }

    private AdminProductResponse response(long id) {
        return AdminProductResponse.from(productAdminService.get(id));
    }

    private interface OnCreate {
    }

    private interface OnChange {
    }

    /** @param sizes 등록할 때만 보낸다. 등록한 뒤에는 사이즈 추가 API를 쓴다. */
    record ProductRequest(
            @NotBlank(message = "Please enter a product name.")
            @jakarta.validation.constraints.Size(max = 100, message = "Product name must be 100 characters or fewer.")
            String name,

            @NotBlank(message = "Please enter a description.")
            @jakarta.validation.constraints.Size(max = 2000, message = "Description must be 2,000 characters or fewer.")
            String description,

            @NotNull(message = "Please enter a regular price.")
            @Min(value = 1, message = "Regular price must be at least 1p.")
            @Max(value = 1_000_000, message = "Regular price must be £10,000 or less.")
            Integer price,

            @Min(value = 1, message = "Sale price must be at least 1p.")
            Integer salePrice,

            @NotNull(message = "Please choose a category.")
            Long categoryId,

            Audience audience,

            @NotNull(message = "Please choose whether this is a clearance product.")
            Boolean clearance,

            @Season
            String season,

            KitType kitType,

            @Min(value = 1, message = "Customisation price must be at least 1p.")
            @Max(value = 10_000, message = "Customisation price must be £100 or less.")
            Integer markingPrice,

            @NotEmpty(groups = OnCreate.class, message = "Please choose at least one size.")
            @Null(groups = OnChange.class, message = "Sizes cannot be changed here. Please add them separately.")
            Set<@NotNull(message = "Please check the sizes.") Size> sizes) {

        ProductRequest {
            name = strip(name);
            description = strip(description);
        }

        private ProductDetails toDetails() {
            return new ProductDetails(name, description, price, salePrice, categoryId, audience, clearance, season,
                    kitType, markingPrice);
        }
    }

    record SizeRequest(@NotNull(message = "Please choose a size.") Size size) {
    }

    record StatusRequest(@NotNull(message = "Please choose a status.") ProductStatus status) {
    }

    record BadgesRequest(
            @NotNull(message = "Please provide the badges to link.")
            Set<@NotNull(message = "Please check the badges.") Long> badgeIds) {
    }

    record ImageOrderRequest(
            @NotNull(message = "Please provide the image order.")
            List<@NotNull(message = "Please check the images.") Long> imageIds) {
    }

    record ProductFilter(
            ProductStatus status,

            @jakarta.validation.constraints.Size(max = 50, message = "Search must be 50 characters or fewer.")
            String q) {

        ProductFilter {
            q = q == null || q.isBlank() ? null : q.strip();
        }
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    record AdminProductResponse(long id, ProductStatus status, String name, String description, int price,
            @Nullable Integer salePrice, AdminCategoryResponse category, @Nullable Audience audience,
            boolean clearance, @Nullable String season,
            @Nullable KitType kitType, @Nullable Integer markingPrice,
            List<VariantResponse> variants, List<ImageResponse> images, List<ProductBadgeResponse> badges,
            Instant createdAt) {

        private static AdminProductResponse from(AdminProduct product) {
            ProductDetails details = product.details();
            return new AdminProductResponse(product.id(), product.status(), details.name(), details.description(),
                    details.price(), details.salePrice(), AdminCategoryResponse.from(product.category()),
                    details.audience(), details.clearance(),
                    details.season(), details.kitType(), details.markingPrice(),
                    product.variants().stream().map(VariantResponse::from).toList(),
                    product.images().stream().map(ImageResponse::from).toList(),
                    product.badges().stream().map(ProductBadgeResponse::from).toList(), product.createdAt());
        }
    }

    record VariantResponse(long id, Size size, int onHand, int reserved, int available) {

        private static VariantResponse from(AdminVariant variant) {
            return new VariantResponse(variant.id(), variant.size(), variant.stock().onHand(),
                    variant.stock().reserved(), variant.stock().available());
        }
    }

    record ImageResponse(long id, String url) {

        private static ImageResponse from(ProductImage image) {
            return new ImageResponse(image.getId(), ImageStorage.urlOf(image.getFileName()));
        }
    }

    record ProductBadgeResponse(long id, String name, int price) {

        private static ProductBadgeResponse from(Badge badge) {
            return new ProductBadgeResponse(badge.getId(), badge.getName(), badge.getPrice());
        }
    }

    /** @param available 모든 사이즈의 판매 가능 수량 합계 */
    record ProductSummaryResponse(long id, String name, int price, @Nullable Integer salePrice,
            ProductStatus status, @Nullable String imageUrl, AdminCategoryResponse category, int available,
            Instant createdAt) {

        private static ProductSummaryResponse from(AdminListedProduct product) {
            return new ProductSummaryResponse(product.id(), product.name(), product.price(), product.salePrice(),
                    product.status(),
                    product.imageFileName() == null ? null : ImageStorage.urlOf(product.imageFileName()),
                    AdminCategoryResponse.from(product.category()), product.available(), product.createdAt());
        }
    }
}
