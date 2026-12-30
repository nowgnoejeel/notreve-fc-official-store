package com.notrevefc.store.inventory.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockChangeRepository extends JpaRepository<StockChange, Long> {

    Page<StockChange> findByVariantId(long variantId, Pageable pageable);
}
