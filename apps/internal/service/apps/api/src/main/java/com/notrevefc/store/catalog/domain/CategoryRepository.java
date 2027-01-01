package com.notrevefc.store.catalog.domain;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByCategoryGroupOrderBySortOrder(CategoryGroup group);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Category c where c.id = :id")
    Optional<Category> findByIdForUpdate(long id);

    /** 상품을 저장하는 동안 카테고리가 바뀌거나 지워지지 않게 한다. 상품끼리는 서로 기다리지 않는다. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select c from Category c where c.id = :id")
    Optional<Category> findByIdForShare(long id);

    @Query("select count(p) > 0 from Product p where p.category.id = :id")
    boolean isUsedByProduct(long id);

    /** 카테고리 목록 전체를 잠근다. */
    @Query(value = "select id from category_list for update", nativeQuery = true)
    int lockList();
}
