package com.notrevefc.store.catalog.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    /** 카테고리까지 함께 가져온다. */
    @Query("select p from Product p join fetch p.category where p.id = :id and p.status = :status")
    Optional<Product> findByIdAndStatus(long id, ProductStatus status);

    /** 상품마다 정해진 순서로 반환한다. */
    @Query("select i from ProductImage i where i.product.id in :productIds order by i.sortOrder")
    List<ProductImage> findImages(Collection<Long> productIds);

    @Query("select v from ProductVariant v where v.product.id in :productIds")
    List<ProductVariant> findVariants(Collection<Long> productIds);

    /** 상품과 연결된 배지까지 함께 가져온다. */
    @Query("select v from ProductVariant v join fetch v.product p left join fetch p.badges where v.id in :variantIds")
    List<ProductVariant> findVariantsWithProduct(Collection<Long> variantIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(long id);
}
