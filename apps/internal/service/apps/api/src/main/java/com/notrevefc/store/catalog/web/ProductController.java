package com.notrevefc.store.catalog.web;

import java.util.List;

import com.notrevefc.store.catalog.application.ProductQueryService;
import com.notrevefc.store.catalog.application.ProductQueryService.ListedProduct;
import com.notrevefc.store.catalog.application.ProductQueryService.ProductCondition;
import com.notrevefc.store.catalog.application.ProductQueryService.ProductFilters;
import com.notrevefc.store.catalog.application.ProductQueryService.ProductPage;
import com.notrevefc.store.catalog.application.ProductQueryService.SizeOption;
import com.notrevefc.store.catalog.domain.Audience;
import com.notrevefc.store.catalog.domain.Badge;
import com.notrevefc.store.catalog.domain.Category;
import com.notrevefc.store.catalog.domain.CategoryGroup;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.Player;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductSort;
import com.notrevefc.store.catalog.domain.Size;
import com.notrevefc.store.catalog.image.ImageStorage;
import com.notrevefc.store.common.PageQuery;
import com.notrevefc.store.common.PageResponse;
import jakarta.validation.Valid;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
class ProductController {

    private final ProductQueryService productQueryService;

    ProductController(ProductQueryService productQueryService) {
        this.productQueryService = productQueryService;
    }

    @GetMapping
    PageResponse<ListedProductResponse> list(@ParameterObject @Valid ProductConditionQuery condition,
            @ParameterObject ProductSortQuery sort, @ParameterObject @Valid PageQuery page) {
        return PageResponse.of(productQueryService.list(condition.toCondition(), sort.sort(), page),
                ListedProductResponse::from);
    }

    @GetMapping("/filters")
    ProductFiltersResponse filters(@ParameterObject @Valid ProductConditionQuery condition) {
        return ProductFiltersResponse.from(productQueryService.filters(condition.toCondition()));
    }

    @GetMapping("/{id}")
    ProductResponse get(@PathVariable long id) {
        return ProductResponse.from(productQueryService.get(id));
    }

    /** @param clearance {@code true}일 때만 조건으로 쓴다. */
    record ProductConditionQuery(
            CategoryGroup group,

            Long categoryId,

            Audience audience,

            Boolean clearance,

            KitType kitType,

            Size size,

            @jakarta.validation.constraints.Size(max = 50, message = "Search must be 50 characters or fewer.")
            String q) {

        ProductConditionQuery {
            q = q == null || q.isBlank() ? null : q.strip();
        }

        private ProductCondition toCondition() {
            return new ProductCondition(group, categoryId, audience, Boolean.TRUE.equals(clearance), kitType, size,
                    q);
        }
    }

    record ProductSortQuery(ProductSort sort) {

        ProductSortQuery {
            sort = sort == null ? ProductSort.LATEST : sort;
        }
    }

    record ListedProductResponse(long id, String name, int price, @Nullable Integer salePrice, String imageUrl,
            boolean soldOut) {

        private static ListedProductResponse from(ListedProduct product) {
            return new ListedProductResponse(product.id(), product.name(), product.price(), product.salePrice(),
                    ImageStorage.urlOf(product.imageFileName()), product.soldOut());
        }
    }

    record CategoryOptionResponse(long id, CategoryGroup group, String name) {

        private static CategoryOptionResponse from(Category category) {
            return new CategoryOptionResponse(category.getId(), category.getGroup(), category.getName());
        }
    }

    record ProductFiltersResponse(List<CategoryOptionResponse> categories, List<Audience> audiences,
            boolean clearance, List<KitType> kitTypes, List<Size> sizes) {

        private static ProductFiltersResponse from(ProductFilters filters) {
            return new ProductFiltersResponse(
                    filters.categories().stream().map(CategoryOptionResponse::from).toList(), filters.audiences(),
                    filters.clearance(), filters.kitTypes(), filters.sizes());
        }
    }

    /** @param marking 이름과 번호를 마킹할 수 없으면 {@code null} */
    record ProductResponse(long id, String name, String description, int price, @Nullable Integer salePrice,
            CategoryOptionResponse category, @Nullable String season, @Nullable KitType kitType, List<String> images,
            List<SizeResponse> variants, @Nullable MarkingOptionResponse marking, List<BadgeOptionResponse> badges) {

        private static ProductResponse from(ProductPage product) {
            ProductDetails details = product.details();
            return new ProductResponse(product.id(), details.name(), details.description(), details.price(),
                    details.salePrice(), CategoryOptionResponse.from(product.category()), details.season(),
                    details.kitType(), product.imageFileNames().stream().map(ImageStorage::urlOf).toList(),
                    product.sizes().stream().map(SizeResponse::from).toList(),
                    details.markingPrice() == null ? null : MarkingOptionResponse.of(details.markingPrice(),
                            product.players()),
                    product.badges().stream().map(BadgeOptionResponse::from).toList());
        }
    }

    record SizeResponse(long id, Size size, boolean soldOut) {

        private static SizeResponse from(SizeOption option) {
            return new SizeResponse(option.variantId(), option.size(), option.soldOut());
        }
    }

    record MarkingOptionResponse(int price, List<PlayerOptionResponse> players) {

        private static MarkingOptionResponse of(int price, List<Player> players) {
            return new MarkingOptionResponse(price, players.stream().map(PlayerOptionResponse::from).toList());
        }
    }

    record PlayerOptionResponse(long id, String name, int number) {

        private static PlayerOptionResponse from(Player player) {
            return new PlayerOptionResponse(player.getId(), player.getName(), player.getNumber());
        }
    }

    record BadgeOptionResponse(long id, String name, int price) {

        private static BadgeOptionResponse from(Badge badge) {
            return new BadgeOptionResponse(badge.getId(), badge.getName(), badge.getPrice());
        }
    }
}
