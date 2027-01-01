package com.notrevefc.store.catalog.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.notrevefc.store.catalog.domain.Audience;
import com.notrevefc.store.catalog.domain.Badge;
import com.notrevefc.store.catalog.domain.CatalogErrorCode;
import com.notrevefc.store.catalog.domain.Category;
import com.notrevefc.store.catalog.domain.CategoryGroup;
import com.notrevefc.store.catalog.domain.CategoryRepository;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.Player;
import com.notrevefc.store.catalog.domain.PlayerRepository;
import com.notrevefc.store.catalog.domain.Product;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductImage;
import com.notrevefc.store.catalog.domain.ProductRepository;
import com.notrevefc.store.catalog.domain.ProductSort;
import com.notrevefc.store.catalog.domain.ProductSpecifications;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.ProductVariant;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.common.BusinessException;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.inventory.Inventory;
import com.notrevefc.store.inventory.StockLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 고객에게 보여줄 상품 조회. 판매 중인 상품만 다룬다. */
@Service
public class ProductQueryService {

    private final ProductRepository products;
    private final ProductFilterQuery filterQuery;
    private final CategoryRepository categories;
    private final PlayerRepository players;
    private final Inventory inventory;

    ProductQueryService(ProductRepository products, ProductFilterQuery filterQuery, CategoryRepository categories,
            PlayerRepository players, Inventory inventory) {
        this.products = products;
        this.filterQuery = filterQuery;
        this.categories = categories;
        this.players = players;
        this.inventory = inventory;
    }

    /** 이미지와 재고는 상품마다 조회하지 않고 한 번에 가져온다. */
    @Transactional(readOnly = true)
    public Page<ListedProduct> list(ProductCondition condition, ProductSort sort, PageQuery page) {
        Page<Product> found = products.findAll(condition.toSpecification(), page.toPageable(sort.order()));
        List<Long> productIds = found.map(Product::getId).getContent();
        Map<Long, String> firstImages = products.findImages(productIds).stream()
                .collect(Collectors.toMap(ProductImage::getProductId, ProductImage::getFileName,
                        (first, next) -> first));
        Map<Long, List<ProductVariant>> variants = products.findVariants(productIds).stream()
                .collect(Collectors.groupingBy(ProductVariant::getProductId));
        Map<Long, StockLevel> levels = inventory.levels(
                variants.values().stream().flatMap(List::stream).map(ProductVariant::getId).toList());
        return found.map(product -> new ListedProduct(product.getId(), product.getName(), product.getPrice(),
                product.getSalePrice(), firstImages.get(product.getId()),
                variants.get(product.getId()).stream().allMatch(variant -> isSoldOut(variant, levels))));
    }

    /**
     * 카테고리는 필터를 바꿔도 그대로 있도록 검색어로만 찾는다. 필터는 다른 값으로 바꿀 수 있도록 자신을 뺀 나머지 조건으로 찾는다.
     * 해제할 수 있도록 이미 고른 값은 항상 더한다.
     */
    @Transactional(readOnly = true)
    public ProductFilters filters(ProductCondition condition) {
        Category selectedCategory = condition.categoryId() == null ? null
                : categories.findById(condition.categoryId()).orElse(null);
        return new ProductFilters(
                options(filterQuery.categories(condition.keywordOnly().toSpecification()), selectedCategory,
                        Category.DISPLAY_ORDER),
                options(filterQuery.audiences(condition.withoutAudience().toSpecification()), condition.audience(),
                        Comparator.naturalOrder()),
                condition.clearance() || products.exists(condition.onClearance().toSpecification()),
                options(filterQuery.kitTypes(condition.withoutKitType().toSpecification()), condition.kitType(),
                        Comparator.naturalOrder()),
                options(filterQuery.sizes(condition.withoutSize().toSpecification()), condition.size(),
                        Comparator.naturalOrder()));
    }

    /** @param selected 고르지 않았으면 {@code null} */
    private static <T> List<T> options(List<T> found, T selected, Comparator<? super T> order) {
        return Stream.concat(found.stream(), Stream.ofNullable(selected)).distinct().sorted(order).toList();
    }

    /** 판매 중이 아닌 상품은 존재 여부를 알리지 않고 없는 상품으로 다룬다. */
    @Transactional(readOnly = true)
    public ProductPage get(long productId) {
        Product product = products.findByIdAndStatus(productId, ProductStatus.ON_SALE)
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.PRODUCT_NOT_FOUND));
        ProductDetails details = product.details();
        List<ProductVariant> variants = product.getVariants();
        Map<Long, StockLevel> levels = inventory.levels(variants.stream().map(ProductVariant::getId).toList());
        return new ProductPage(product.getId(), details, product.getCategory(),
                product.getImages().stream().map(ProductImage::getFileName).toList(),
                variants.stream()
                        .map(variant -> new SizeOption(variant.getId(), variant.getSize(), isSoldOut(variant, levels)))
                        .toList(),
                details.markingPrice() == null ? List.of() : players.findAllByOrderByNumber(),
                product.getBadges());
    }

    private static boolean isSoldOut(ProductVariant variant, Map<Long, StockLevel> levels) {
        return levels.get(variant.getId()).available() <= 0;
    }

    /**
     * 쓰지 않는 조건은 {@code null}이다.
     *
     * @param clearance 클리어런스 상품만 찾을지
     */
    public record ProductCondition(CategoryGroup group, Long categoryId, Audience audience, boolean clearance,
            KitType kitType, Size size, String keyword) {

        private ProductCondition keywordOnly() {
            return new ProductCondition(null, null, null, false, null, null, keyword);
        }

        private ProductCondition withoutAudience() {
            return new ProductCondition(group, categoryId, null, clearance, kitType, size, keyword);
        }

        private ProductCondition onClearance() {
            return new ProductCondition(group, categoryId, audience, true, kitType, size, keyword);
        }

        private ProductCondition withoutKitType() {
            return new ProductCondition(group, categoryId, audience, clearance, null, size, keyword);
        }

        private ProductCondition withoutSize() {
            return new ProductCondition(group, categoryId, audience, clearance, kitType, null, keyword);
        }

        private Specification<Product> toSpecification() {
            List<Specification<Product>> conditions = new ArrayList<>();
            conditions.add(ProductSpecifications.hasStatus(ProductStatus.ON_SALE));
            if (group != null) {
                conditions.add(ProductSpecifications.inGroup(group));
            }
            if (categoryId != null) {
                conditions.add(ProductSpecifications.inCategory(categoryId));
            }
            if (audience != null) {
                conditions.add(ProductSpecifications.forAudience(audience));
            }
            if (clearance) {
                conditions.add(ProductSpecifications.onClearance());
            }
            if (size != null) {
                conditions.add(ProductSpecifications.hasSize(size));
            }
            if (kitType != null) {
                conditions.add(ProductSpecifications.hasKitType(kitType));
            }
            if (keyword != null) {
                conditions.add(ProductSpecifications.nameContains(keyword));
            }
            return Specification.allOf(conditions);
        }
    }

    /** @param clearance 클리어런스로 더 좁힐 수 있는지 */
    public record ProductFilters(List<Category> categories, List<Audience> audiences, boolean clearance,
            List<KitType> kitTypes, List<Size> sizes) {
    }

    /** @param soldOut 모든 사이즈가 품절인지 */
    public record ListedProduct(long id, String name, int price, Integer salePrice, String imageFileName,
            boolean soldOut) {
    }

    /** @param players 이름과 번호를 마킹할 수 없으면 비어 있다. */
    public record ProductPage(long id, ProductDetails details, Category category, List<String> imageFileNames,
            List<SizeOption> sizes, List<Player> players, List<Badge> badges) {
    }

    public record SizeOption(long variantId, Size size, boolean soldOut) {
    }
}
