package com.notrevefc.store.cart.domain;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    /** 담은 순서로 반환한다. */
    List<CartItem> findByMemberIdOrderById(long memberId);

    Optional<CartItem> findByIdAndMemberId(long id, long memberId);

    /**
     * 장바구니가 없으면 만든다. 만든 행이 되돌려지면 기다리던 요청끼리 교착될 수 있으므로,
     * 다른 작업과 묶지 않고 바로 커밋되도록 트랜잭션 밖에서 호출해야 한다.
     */
    @Transactional
    @Modifying
    @Query(value = "insert into cart (member_id) values (:memberId) on duplicate key update member_id = member_id",
            nativeQuery = true)
    void createCart(long memberId);

    /** 회원의 장바구니를 잠근다. 담은 적이 없어 장바구니가 없으면 비어 있다. */
    @Query(value = "select member_id from cart where member_id = :memberId for update", nativeQuery = true)
    Optional<Long> lockCart(long memberId);
}
