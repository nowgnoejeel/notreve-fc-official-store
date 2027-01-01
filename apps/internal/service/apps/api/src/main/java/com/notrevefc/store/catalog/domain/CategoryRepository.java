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

    /** 카테고리 목록 전체를 잠근다. */
    @Query(value = "select id from category_list for update", nativeQuery = true)
    int lockList();
}
