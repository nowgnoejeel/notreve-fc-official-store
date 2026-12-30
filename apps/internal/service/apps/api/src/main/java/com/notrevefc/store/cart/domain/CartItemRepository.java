package com.notrevefc.store.cart.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    /** 담은 순서로 반환한다. */
    List<CartItem> findByMemberIdOrderById(long memberId);

    Optional<CartItem> findByIdAndMemberId(long id, long memberId);

    /** 회원의 장바구니를 잠근다. 아직 없으면 만들면서 잠근다. */
    @Modifying
    @Query(value = "insert into cart (member_id) values (:memberId) on duplicate key update member_id = member_id",
            nativeQuery = true)
    void lockCart(long memberId);
}
