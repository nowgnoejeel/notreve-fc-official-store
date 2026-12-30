package com.notrevefc.store.cart;

import java.util.List;
import java.util.Map;

import com.notrevefc.store.cart.application.CartService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 다른 모듈이 쓰는 장바구니 기능. 항목은 담은 순서로 반환한다. */
@Service
public class Cart {

    private final CartService cartService;

    Cart(CartService cartService) {
        this.cartService = cartService;
    }

    public List<CartLine> lines(long memberId) {
        return cartService.lines(memberId);
    }

    /**
     * 호출한 트랜잭션이 끝날 때까지 장바구니를 바꾸지 못하게 잠근다.
     * 최신 항목을 읽도록 그 트랜잭션에서 다른 조회보다 먼저 호출해야 한다.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public List<CartLine> lockLines(long memberId) {
        return cartService.lockLines(memberId);
    }

    /**
     * 주문한 수량만큼 항목에서 뺀다. 남는 수량이 없으면 항목을 지우고, 이미 지워진 항목은 넘어간다.
     * 최신 항목을 읽도록 호출한 트랜잭션에서 일반 조회보다 먼저 호출해야 한다.
     *
     * @param quantities 항목 ID별 수량
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void removeOrdered(long memberId, Map<Long, Integer> quantities) {
        cartService.removeOrdered(memberId, quantities);
    }
}
