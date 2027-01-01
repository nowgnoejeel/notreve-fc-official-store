package com.notrevefc.store.catalog.application;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.notrevefc.store.catalog.domain.Badge;
import com.notrevefc.store.catalog.domain.BadgeRepository;
import com.notrevefc.store.catalog.domain.CatalogErrorCode;
import com.notrevefc.store.catalog.domain.Category;
import com.notrevefc.store.catalog.domain.CategoryRepository;
import com.notrevefc.store.catalog.domain.Product;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductImage;
import com.notrevefc.store.catalog.domain.ProductRepository;
import com.notrevefc.store.catalog.domain.ProductSpecifications;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.ProductVariant;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.inventory.StockLevel;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 상품을 바꿀 때는 상품 행을 먼저 잠가 사이즈와 상태가 동시 요청에도 맞게 한다. */
@Service
public class ProductAdminService {

    private final ProductRepository products;
    private final CategoryRepository categories;
    private final BadgeRepository badges;
    private final Inventory inventory;

    ProductAdminService(ProductRepository products, CategoryRepository categories, BadgeRepository badges,
            Inventory inventory) {
        this.products = products;
        this.categories = categories;
        this.badges = badges;
        this.inventory = inventory;
    }

    @Transactional
    public long create(ProductDetails details, Set<Size> sizes) {
        Product product = products.save(new Product(details, lockCategory(details), sizes));
        inventory.open(product.getVariants().stream().map(ProductVariant::getId).toList());
        return product.getId();
    }

    @Transactional
    public void change(long productId, ProductDetails details) {
        Product product = lockProduct(productId);
        product.change(details, lockCategory(details));
    }

    @Transactional
    public void addSize(long productId, Size size) {
        ProductVariant variant = lockProduct(productId).addSize(size);
        products.flush();
        inventory.open(List.of(variant.getId()));
    }

    /** 연결된 배지를 {@code badgeIds}로 모두 교체한다. */
    @Transactional
    public void changeBadges(long productId, Set<Long> badgeIds) {
        Product product = lockProduct(productId);
        List<Badge> newBadges = badges.findAllByIdForUpdate(badgeIds);
        if (newBadges.size() != badgeIds.size()) {
            throw new BusinessException(CatalogErrorCode.BADGE_NOT_FOUND);
        }
        product.changeBadges(newBadges);
    }

    @Transactional
    public void changeStatus(long productId, ProductStatus status) {
        lockProduct(productId).changeStatus(status);
    }

    @Transactional(readOnly = true)
    public AdminProduct get(long productId) {
        Product product = products.findById(productId).orElseThrow(ProductAdminService::productNotFound);
        List<ProductVariant> variants = product.getVariants();
        Map<Long, StockLevel> levels = inventory.levels(variants.stream().map(ProductVariant::getId).toList());
        return new AdminProduct(product.getId(), product.getStatus(), product.details(),
                categories.findById(product.getCategory().getId()).orElseThrow(),
                variants.stream()
                        .map(variant -> new AdminVariant(variant.getId(), variant.getSize(),
                                levels.get(variant.getId())))
                        .toList(),
                product.getImages(), product.getBadges(), product.getCreatedAt());
    }

    /**
     * 최신순으로 반환한다. 카테고리와 사진, 재고는 상품마다 조회하지 않고 한 번에 가져온다.
     *
     * @param status 거르지 않으면 {@code null}
     * @param keyword 검색하지 않으면 {@code null}
     */
    @Transactional(readOnly = true)
    public Page<AdminListedProduct> list(@Nullable ProductStatus status, @Nullable String keyword, PageQuery page) {
        Page<Product> found = products.findAll(ProductSpecifications.matches(status, keyword),
                page.toPageable(Sort.by("id").descending()));
        List<Long> productIds = found.map(Product::getId).getContent();
        Map<Long, String> firstImages = products.findFirstImages(productIds);
        Map<Long, Category> categoriesById = categories
                .findAllById(found.stream().map(product -> product.getCategory().getId()).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
        Map<Long, Integer> available = availableByProduct(productIds);
        return found.map(product -> new AdminListedProduct(product.getId(), product.getName(), product.getPrice(),
                product.getSalePrice(), product.getStatus(), firstImages.get(product.getId()),
                categoriesById.get(product.getCategory().getId()), available.get(product.getId()),
                product.getCreatedAt()));
    }

    /** 상품 ID별로 모든 사이즈의 판매 가능 수량을 더한다. */
    private Map<Long, Integer> availableByProduct(List<Long> productIds) {
        List<ProductVariant> variants = products.findVariants(productIds);
        Map<Long, StockLevel> levels = inventory.levels(variants.stream().map(ProductVariant::getId).toList());
        return variants.stream().collect(Collectors.groupingBy(ProductVariant::getProductId,
                Collectors.summingInt(variant -> levels.get(variant.getId()).available())));
    }

    private Product lockProduct(long productId) {
        return products.findByIdForUpdate(productId).orElseThrow(ProductAdminService::productNotFound);
    }

    private Category lockCategory(ProductDetails details) {
        return categories.findByIdForShare(details.categoryId())
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.CATEGORY_NOT_FOUND));
    }

    private static BusinessException productNotFound() {
        return new BusinessException(CatalogErrorCode.PRODUCT_NOT_FOUND);
    }

    /**
     * @param imageFileName 사진이 없으면 {@code null}
     * @param available 모든 사이즈의 판매 가능 수량 합계
     */
    public record AdminListedProduct(long id, String name, int price, @Nullable Integer salePrice,
            ProductStatus status, @Nullable String imageFileName, Category category, int available,
            Instant createdAt) {
    }

    public record AdminProduct(long id, ProductStatus status, ProductDetails details, Category category,
            List<AdminVariant> variants, List<ProductImage> images, List<Badge> badges, Instant createdAt) {
    }

    public record AdminVariant(long id, Size size, StockLevel stock) {
    }
}
