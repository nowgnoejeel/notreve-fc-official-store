package com.notrevefc.store.catalog.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BadgeRepository extends JpaRepository<Badge, Long> {

    List<Badge> findAllByOrderById();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Badge b where b.id = :id")
    Optional<Badge> findByIdForUpdate(long id);

    /** 배지 목록 전체를 잠근다. */
    @Query(value = "select id from badge_list for update", nativeQuery = true)
    int lockList();

    /** 교착을 막기 위해 항상 ID 순서로 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Badge b where b.id in :ids order by b.id")
    List<Badge> findAllByIdForUpdate(Collection<Long> ids);

    @Query("select count(p) > 0 from Product p join p.badges b where b.id = :id")
    boolean isUsedByProduct(long id);
}
