package com.notrevefc.store;

import java.util.Set;

import com.notrevefc.store.catalog.application.ProductAdminService;
import com.notrevefc.store.catalog.domain.KitType;
import com.notrevefc.store.catalog.domain.ProductDetails;
import com.notrevefc.store.catalog.domain.ProductStatus;
import com.notrevefc.store.catalog.domain.Size;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;

/** 상품 기능이 아닌 테스트에서 판매 중인 상품이 필요할 때 쓴다. */
@TestComponent
public class TestCatalog {

    /** 마이그레이션으로 넣은 카테고리의 ID */
    public static final long KIT_SHIRTS = 1;
    public static final long KIT_SHORTS = 2;
    public static final long KIT_SOCKS = 3;
    public static final long TRAINING_TOPS = 4;
    public static final long CLOTHING_T_SHIRTS = 7;
    public static final long RETRO_SHIRTS = 14;
    public static final long HEADWEAR = 16;

    private final JdbcTemplate jdbc;
    private final ProductAdminService productAdminService;

    TestCatalog(JdbcTemplate jdbc, ProductAdminService productAdminService) {
        this.jdbc = jdbc;
        this.productAdminService = productAdminService;
    }

    /** @return 상품 ID */
    public long onSale(ProductDetails details, Size... sizes) {
        long id = productAdminService.create(details, Set.of(sizes));
        StoreTables.addImage(jdbc, id);
        productAdminService.changeStatus(id, ProductStatus.ON_SALE);
        return id;
    }

    public long variantId(long productId, Size size) {
        return jdbc.queryForObject("select id from product_variant where product_id = ? and size = ?",
                Long.class, productId, size.name());
    }

    /** @param markingPrice 이름과 번호를 마킹할 수 없으면 {@code null} */
    public static ProductDetails kit(int price, Integer salePrice, Integer markingPrice) {
        return new ProductDetails("홈 유니폼", "설명", price, salePrice, KIT_SHIRTS, null, false, "2026-27",
                KitType.HOME, markingPrice);
    }

    public static ProductDetails training(int price) {
        return new ProductDetails("트레이닝", "설명", price, null, TRAINING_TOPS, null, false, null, null, null);
    }
}
