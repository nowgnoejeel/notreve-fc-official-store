create table stock (
    -- 상품 옵션 ID. 다른 모듈의 테이블이라 외래 키를 두지 않는다.
    variant_id bigint not null,
    on_hand    int    not null,
    reserved   int    not null,
    primary key (variant_id),
    constraint ck_stock_quantity check (reserved >= 0 and on_hand >= reserved)
);

create table stock_change (
    id            bigint       not null auto_increment,
    variant_id    bigint       not null,
    type          varchar(20)  not null,
    quantity      int          not null,
    on_hand_after int          not null,
    reason        varchar(200) not null,
    -- 관리자가 직접 바꾸지 않았으면 비어 있다.
    admin_id      bigint,
    created_at    datetime(6)  not null,
    primary key (id),
    constraint fk_stock_change_stock foreign key (variant_id) references stock (variant_id),
    index ix_stock_change_variant (variant_id, id)
);
