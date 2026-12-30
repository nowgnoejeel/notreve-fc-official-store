package com.notrevefc.store.catalog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** 상품에 연결된 이미지. 파일은 디스크에 있고 여기에는 이름과 순서만 둔다. */
@Entity
public class ProductImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Product product;

    private String fileName;

    private int sortOrder;

    protected ProductImage() {
    }

    ProductImage(Product product, String fileName, int sortOrder) {
        this.product = product;
        this.fileName = fileName;
        this.sortOrder = sortOrder;
    }

    void moveTo(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return product.getId();
    }

    public String getFileName() {
        return fileName;
    }

    int getSortOrder() {
        return sortOrder;
    }
}
