-- 주문과 회원은 다른 모듈의 테이블이라 외래 키를 두지 않는다. 카드 토큰은 저장하지 않는다.
create table payment (
    id              bigint      not null auto_increment,
    order_id        bigint      not null,
    member_id       bigint      not null,
    -- 결제사에 보내는 결제 번호. 같은 번호로 다시 요청해도 한 번만 결제된다.
    reference       varchar(36) not null,
    -- 금액은 모두 펜스 단위다.
    amount          int         not null,
    status          varchar(20) not null,
    -- 승인되지 않았으면 비어 있다.
    approved_amount int,
    requested_at    datetime(6) not null,
    -- 결과를 모르면 비어 있다.
    resolved_at     datetime(6),
    -- 결제사에 결과를 조회할 시각. 더 조회하지 않으면 비어 있다.
    next_check_at   datetime(6),
    primary key (id),
    constraint uk_payment_order unique (order_id),
    constraint uk_payment_reference unique (reference),
    index ix_payment_next_check_at (next_check_at)
);

-- 결제한 뒤 장바구니에서 뺄 항목. 이 열이 생기기 전의 주문은 비어 있다.
alter table order_item
    add column cart_item_id bigint;
