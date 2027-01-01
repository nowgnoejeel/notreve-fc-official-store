package com.notrevefc.store.catalog.domain;

import java.util.Comparator;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 상품의 종류. 기존 상품이 규칙에 어긋나지 않도록 상품 유형은 만든 뒤에 바꿀 수 없다. */
@Entity
public class Category {

    /** 묶음과 묶음 안의 순서대로 보여준다. */
    public static final Comparator<Category> DISPLAY_ORDER =
            Comparator.comparing(Category::getGroup).thenComparing(Category::getSortOrder);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private CategoryGroup categoryGroup;

    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private ProductType productType;

    private int sortOrder;

    protected Category() {
    }

    /** @param sortOrder 묶음 안의 순서 */
    public Category(CategoryGroup group, String name, ProductType productType, int sortOrder) {
        this.categoryGroup = group;
        this.name = name;
        this.productType = productType;
        this.sortOrder = sortOrder;
    }

    public void rename(String name) {
        this.name = name;
    }

    public void moveTo(CategoryGroup group, int sortOrder) {
        this.categoryGroup = group;
        this.sortOrder = sortOrder;
    }

    public void changeOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public CategoryGroup getGroup() {
        return categoryGroup;
    }

    public String getName() {
        return name;
    }

    public ProductType getProductType() {
        return productType;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
