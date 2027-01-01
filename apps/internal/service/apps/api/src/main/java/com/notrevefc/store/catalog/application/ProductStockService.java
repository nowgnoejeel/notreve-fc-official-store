package com.notrevefc.store.catalog.application;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.notrevefc.store.catalog.domain.Product;
import com.notrevefc.store.catalog.domain.ProductImage;
import com.notrevefc.store.catalog.domain.ProductRepository;
import com.notrevefc.store.catalog.domain.ProductSpecifications;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.ProductVariant;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.inventory.StockLevel;
import com.notrevefc.store.inventory.VariantStock;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 모든 상품의 재고 목록. 상품은 여기서 고르고, 수량으로 정렬하고 나누는 일은 재고 모듈에 맡긴다. */
@Service
public class ProductStockService {

    private final ProductRepository products;
    private final ProductFilterQuery filterQuery;
    private final Inventory inventory;

    ProductStockService(ProductRepository products, ProductFilterQuery filterQuery, Inventory inventory) {
        this.products = products;
        this.filterQuery = filterQuery;
        this.inventory = inventory;
    }

    /**
     * 판매 가능 수량이 적은 순으로 반환한다.
     *
     * @param status 거르지 않으면 {@code null}
     * @param keyword 검색하지 않으면 {@code null}
     * @param maxAvailable 판매 가능 수량이 이 값 이하인 옵션만 찾는다. 거르지 않으면 {@code null}
     */
    @Transactional(readOnly = true)
    public Page<ListedStock> list(@Nullable ProductStatus status, @Nullable String keyword,
            @Nullable Integer maxAvailable, PageQuery page) {
        List<Long> variantIds = filterQuery.variantIds(ProductSpecifications.matches(status, keyword));
        if (variantIds.isEmpty()) {
            return Page.empty(page.toPageable(Sort.unsorted()));
        }
        Page<VariantStock> stocks = inventory.lowest(variantIds, maxAvailable, page);
        Map<Long, ProductVariant> variants = products
                .findVariantsWithProduct(stocks.map(VariantStock::variantId).getContent()).stream()
                .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
        List<Long> productIds = variants.values().stream().map(ProductVariant::getProductId).distinct().toList();
        Map<Long, String> firstImages = products.findImages(productIds).stream()
                .collect(Collectors.toMap(ProductImage::getProductId, ProductImage::getFileName,
                        (first, next) -> first));
        return stocks.map(stock -> {
            ProductVariant variant = variants.get(stock.variantId());
            Product product = variant.getProduct();
            return new ListedStock(variant.getId(), variant.getSize(), product.getId(), product.getName(),
                    firstImages.get(product.getId()), product.getStatus(), stock.level());
        });
    }

    /** @param imageFileName 사진이 없으면 {@code null} */
    public record ListedStock(long variantId, Size size, long productId, String productName,
            @Nullable String imageFileName, ProductStatus productStatus, StockLevel level) {
    }
}
