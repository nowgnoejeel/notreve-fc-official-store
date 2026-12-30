package com.notrevefc.store.catalog.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.notrevefc.store.common.BusinessException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String description;

    private int price;

    private Integer salePrice;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private ProductStatus status;

    @ElementCollection
    @CollectionTable(name = "product_category", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "category")
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Set<Category> categories = new HashSet<>();

    private String season;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private KitType kitType;

    private Integer markingPrice;

    @OneToMany(mappedBy = "product", cascade = CascadeType.PERSIST)
    private List<ProductVariant> variants = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "product_badge", joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "badge_id"))
    private Set<Badge> badges = new HashSet<>();

    private Instant createdAt;

    protected Product() {
    }

    public Product(ProductDetails details, Set<Size> sizes) {
        change(details);
        sizes.forEach(this::addSize);
        this.status = ProductStatus.DRAFT;
        this.createdAt = Instant.now();
    }

    public void change(ProductDetails details) {
        validate(details);
        // 유니폼이 아닌 상품은 시즌이 없으므로 분류를 바꾸는 경우도 함께 막는다.
        if (!badges.isEmpty() && !Objects.equals(season, details.season())) {
            throw new BusinessException(CatalogErrorCode.BADGE_SEASON_MISMATCH);
        }
        this.name = details.name();
        this.description = details.description();
        this.price = details.price();
        this.salePrice = details.salePrice();
        this.categories.retainAll(details.categories());
        this.categories.addAll(details.categories());
        this.season = details.season();
        this.kitType = details.kitType();
        this.markingPrice = details.markingPrice();
    }

    private static void validate(ProductDetails details) {
        if (details.salePrice() != null && details.salePrice() >= details.price()) {
            throw new BusinessException(CatalogErrorCode.SALE_PRICE_INVALID);
        }
        boolean kit = details.categories().contains(Category.KIT);
        if ((details.season() != null) != kit || (details.kitType() != null) != kit) {
            throw new BusinessException(CatalogErrorCode.KIT_INFO_INVALID);
        }
        if (details.markingPrice() != null && !kit) {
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
        if (!newBadges.stream().allMatch(badge -> badge.getSeason().equals(season))) {
            throw new BusinessException(CatalogErrorCode.BADGE_NOT_ALLOWED);
        }
        badges.retainAll(newBadges);
        badges.addAll(newBadges);
    }

    public void changeStatus(ProductStatus next) {
        if (!status.canChangeTo(next)) {
            throw new BusinessException(CatalogErrorCode.PRODUCT_STATUS_NOT_CHANGEABLE);
        }
        this.status = next;
    }

    public ProductDetails details() {
        return new ProductDetails(name, description, price, salePrice, Set.copyOf(categories), season, kitType,
                markingPrice);
    }

    /** {@link Size}를 선언한 순서로 반환한다. */
    public List<ProductVariant> getVariants() {
        return variants.stream().sorted(Comparator.comparing(ProductVariant::getSize)).toList();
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

    public ProductStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
