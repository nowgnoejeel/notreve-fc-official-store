package com.notrevefc.store.inventory.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StockRepository extends JpaRepository<Stock, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.variantId = :variantId")
    Optional<Stock> findByIdForUpdate(long variantId);

    /** 여러 행을 잠글 때 서로 기다리지 않도록 ID 순서로 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.variantId in :variantIds order by s.variantId")
    List<Stock> findAllByIdForUpdate(Collection<Long> variantIds);

    /** 판매 가능 수량이 적은 순으로 반환한다. */
    @Query("""
            select s from Stock s
            where s.variantId in :variantIds
              and (:maxAvailable is null or s.onHand - s.reserved <= :maxAvailable)
            order by s.onHand - s.reserved, s.variantId
            """)
    Page<Stock> findLowest(Collection<Long> variantIds, @Nullable Integer maxAvailable, Pageable pageable);
}
