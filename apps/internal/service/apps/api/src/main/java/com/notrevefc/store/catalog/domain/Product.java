package com.notrevefc.store.catalog.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.notrevefc.store.common.BusinessException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class Product {

    private static final int MAX_IMAGES = 8;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String description;

    private int price;

    private Integer salePrice;

    /** 실제 판매가. 정렬할 때만 쓰며 DB가 계산한다. */
    @Column(insertable = false, updatable = false)
    private int sellingPrice;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private ProductStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    private Category category;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Audience audience;

    private boolean clearance;

    private String season;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private KitType kitType;

    private Integer markingPrice;

    @OneToMany(mappedBy = "product", cascade = CascadeType.PERSIST)
    private List<ProductVariant> variants = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.PERSIST, orphanRemoval = true)
    private List<ProductImage> images = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "product_badge", joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "badge_id"))
    private Set<Badge> badges = new HashSet<>();

    private Instant createdAt;

    protected Product() {
    }

    /** @param category {@code details}의 카테고리 */
    public Product(ProductDetails details, Category category, Set<Size> sizes) {
        change(details, category);
        sizes.forEach(this::addSize);
        this.status = ProductStatus.DRAFT;
        this.createdAt = Instant.now();
    }

    /** @param category {@code details}의 카테고리 */
    public void change(ProductDetails details, Category category) {
        validate(details, category.getProductType());
        if (!badges.isEmpty() && !category.getProductType().isCustomisable()) {
            throw new BusinessException(CatalogErrorCode.BADGE_STILL_LINKED);
        }
        this.name = details.name();
        this.description = details.description();
        this.price = details.price();
        this.salePrice = details.salePrice();
        this.category = category;
        this.audience = details.audience();
        this.clearance = details.clearance();
        this.season = details.season();
        this.kitType = details.kitType();
        this.markingPrice = details.markingPrice();
    }

    private static void validate(ProductDetails details, ProductType type) {
        if (details.salePrice() != null && details.salePrice() >= details.price()) {
            throw new BusinessException(CatalogErrorCode.SALE_PRICE_INVALID);
        }
        if (details.clearance() && details.salePrice() == null) {
            throw new BusinessException(CatalogErrorCode.CLEARANCE_SALE_PRICE_REQUIRED);
        }
        if ((details.season() != null) != type.isKit() || (details.kitType() != null) != type.isKit()) {
            throw new BusinessException(CatalogErrorCode.KIT_INFO_INVALID);
        }
        if (details.markingPrice() != null && !type.isCustomisable()) {
            throw new BusinessException(CatalogErrorCode.MARKING_NOT_ALLOWED);
        }
    }

    public ProductVariant addSize(Size size) {
        if (variants.stream().anyMatch(variant -> variant.getSize() == size)) {
            throw new BusinessException(CatalogErrorCode.SIZE_DUPLICATED);
        }
        ProductVariant variant = new ProductVariant(this, size);
        variants.add(variant);
        return variant;
    }

    /** 연결할 배지를 {@code newBadges}로 모두 교체한다. */
    public void changeBadges(Collection<Badge> newBadges) {
        if (!newBadges.isEmpty() && !category.getProductType().isCustomisable()) {
            throw new BusinessException(CatalogErrorCode.BADGE_NOT_ALLOWED);
        }
        badges.retainAll(newBadges);
        badges.addAll(newBadges);
    }

    /** 새 이미지는 맨 뒤에 놓는다. */
    public ProductImage addImage(String fileName) {
        if (images.size() >= MAX_IMAGES) {
            throw new BusinessException(CatalogErrorCode.IMAGE_LIMIT_EXCEEDED);
        }
        int sortOrder = images.stream().mapToInt(ProductImage::getSortOrder).max().orElse(-1) + 1;
        ProductImage image = new ProductImage(this, fileName, sortOrder);
        images.add(image);
        return image;
    }

    /** @return 지운 이미지의 파일 이름 */
    public String removeImage(long imageId) {
        ProductImage image = images.stream()
                .filter(candidate -> candidate.getId() == imageId)
                .findFirst()
                .orElseThrow(() -> new BusinessException(CatalogErrorCode.IMAGE_NOT_FOUND));
        if (status == ProductStatus.ON_SALE && images.size() == 1) {
            throw new BusinessException(CatalogErrorCode.IMAGE_REQUIRED);
        }
        images.remove(image);
        return image.getFileName();
    }

    /** @param imageIds 상품의 모든 이미지 ID를 한 번씩 담은 새 순서 */
    public void changeImageOrder(List<Long> imageIds) {
        List<Long> currentIds = images.stream().map(ProductImage::getId).sorted().toList();
        if (!imageIds.stream().sorted().toList().equals(currentIds)) {
            throw new BusinessException(CatalogErrorCode.IMAGE_ORDER_INVALID);
        }
        images.forEach(image -> image.moveTo(imageIds.indexOf(image.getId())));
    }

    public void changeStatus(ProductStatus next) {
        if (!status.canChangeTo(next)) {
            throw new BusinessException(CatalogErrorCode.PRODUCT_STATUS_NOT_CHANGEABLE);
        }
        if (next == ProductStatus.ON_SALE && images.isEmpty()) {
            throw new BusinessException(CatalogErrorCode.IMAGE_REQUIRED);
        }
        this.status = next;
    }

    public ProductDetails details() {
        return new ProductDetails(name, description, price, salePrice, category.getId(), audience, clearance, season,
                kitType, markingPrice);
    }

    /** {@link Size}를 선언한 순서로 반환한다. */
    public List<ProductVariant> getVariants() {
        return variants.stream().sorted(Comparator.comparing(ProductVariant::getSize)).toList();
    }

    /** 관리자가 정한 순서로 반환한다. */
    public List<ProductImage> getImages() {
        return images.stream().sorted(Comparator.comparing(ProductImage::getSortOrder)).toList();
    }

    /** 등록한 순서로 반환한다. */
    public List<Badge> getBadges() {
        return badges.stream().sorted(Comparator.comparing(Badge::getId)).toList();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getPrice() {
        return price;
    }

    public Integer getSalePrice() {
        return salePrice;
    }

    public Category getCategory() {
        return category;
    }

    /** 이름과 번호를 마킹할 수 없으면 {@code null}이다. */
    public Integer getMarkingPrice() {
        return markingPrice;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
