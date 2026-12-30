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

    Optional<Product> findByIdAndStatus(long id, ProductStatus status);

    /** 상품마다 정해진 순서로 반환한다. */
    @Query("select i from ProductImage i where i.product.id in :productIds order by i.sortOrder")
    List<ProductImage> findImages(Collection<Long> productIds);

    @Query("select v from ProductVariant v where v.product.id in :productIds")
    List<ProductVariant> findVariants(Collection<Long> productIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(long id);
}
