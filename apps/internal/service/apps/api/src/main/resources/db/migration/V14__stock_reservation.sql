-- 지금까지는 선점이 없었으므로 기존 이력의 선점 수량은 0이다.
alter table stock_change
    add column reserved_after int not null default 0 after on_hand_after,
    -- 주문 때문에 바뀐 것이 아니면 비어 있다. 다른 모듈의 테이블이라 외래 키를 두지 않는다.
    add column order_id bigint after admin_id;

alter table stock_change
    alter column reserved_after drop default;
