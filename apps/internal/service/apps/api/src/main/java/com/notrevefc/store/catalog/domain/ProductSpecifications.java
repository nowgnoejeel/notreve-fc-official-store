package com.notrevefc.store.catalog.domain;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

/** 상품 목록의 조건. */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    /**
     * 관리자 목록의 조건.
     *
     * @param status 거르지 않으면 {@code null}
     * @param keyword 검색하지 않으면 {@code null}
     */
    public static Specification<Product> matches(@Nullable ProductStatus status, @Nullable String keyword) {
        List<Specification<Product>> conditions = new ArrayList<>();
        if (status != null) {
            conditions.add(hasStatus(status));
        }
        if (keyword != null) {
            conditions.add(nameContains(keyword));
        }
        return Specification.allOf(conditions);
    }

    public static Specification<Product> hasStatus(ProductStatus status) {
        return (product, query, builder) -> builder.equal(product.get("status"), status);
    }

    public static Specification<Product> inCategory(long categoryId) {
        return (product, query, builder) -> builder.equal(product.get("category").get("id"), categoryId);
    }

    public static Specification<Product> inGroup(CategoryGroup group) {
        return (product, query, builder) -> builder.equal(product.get("category").get("categoryGroup"), group);
    }

    public static Specification<Product> onClearance() {
        return (product, query, builder) -> builder.isTrue(product.get("clearance"));
    }

    public static Specification<Product> forAudience(Audience audience) {
        return (product, query, builder) -> builder.equal(product.get("audience"), audience);
    }

    /** 품절이어도 그 사이즈로 등록한 상품이면 포함한다. */
    public static Specification<Product> hasSize(Size size) {
        return (product, query, builder) -> {
            Subquery<Integer> variants = query.subquery(Integer.class);
            Root<ProductVariant> variant = variants.from(ProductVariant.class);
            return builder.exists(variants.select(builder.literal(1))
                    .where(builder.equal(variant.get("product"), product), builder.equal(variant.get("size"), size)));
        };
    }

    public static Specification<Product> hasKitType(KitType kitType) {
        return (product, query, builder) -> builder.equal(product.get("kitType"), kitType);
    }

    /** 이름의 일부가 같은 상품. {@code %}와 {@code _}도 글자 그대로 찾는다. */
    public static Specification<Product> nameContains(String keyword) {
        String escaped = keyword.replaceAll("[!%_]", "!$0");
        return (product, query, builder) -> builder.like(product.get("name"), "%" + escaped + "%", '!');
    }
}
