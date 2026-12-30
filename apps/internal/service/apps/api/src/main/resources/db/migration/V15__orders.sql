-- 회원과 상품은 다른 모듈의 테이블이라 외래 키를 두지 않는다. 주문한 때의 값을 그대로 저장한다.
create table orders (
    id                      bigint       not null auto_increment,
    order_number            varchar(20)  not null,
    member_id               bigint       not null,
    -- 대소문자만 다른 키를 같은 키로 보지 않게 한다.
    idempotency_key         varchar(64)  character set utf8mb4 collate utf8mb4_0900_bin not null,
    status                  varchar(20)  not null,
    -- 금액은 모두 펜스 단위다.
    items_amount            int          not null,
    shipping_fee            int          not null,
    total_amount            int          not null,
    recipient               varchar(100) not null,
    phone                   varchar(30)  not null,
    country_code            varchar(2)   not null,
    address1                varchar(255) not null,
    address2                varchar(255),
    city                    varchar(100) not null,
    state                   varchar(100),
    postal_code             varchar(20),
    -- 마킹이나 배지가 없으면 비어 있다.
    customisation_agreed_at datetime(6),
    expires_at              datetime(6)  not null,
    created_at              datetime(6)  not null,
    primary key (id),
    constraint uk_orders_order_number unique (order_number),
    constraint uk_orders_idempotency_key unique (member_id, idempotency_key),
    index ix_orders_member (member_id, id),
    index ix_orders_status_expires_at (status, expires_at)
);

create table order_item (
    id             bigint       not null auto_increment,
    order_id       bigint       not null,
    product_id     bigint       not null,
    variant_id     bigint       not null,
    product_name   varchar(100) not null,
    size           varchar(20)  not null,
    -- 마킹과 배지를 뺀 판매가
    unit_price     int          not null,
    -- 마킹하지 않으면 이름과 번호가 비어 있고 금액은 0이다.
    marking_name   varchar(20),
    marking_number int,
    marking_price  int          not null,
    -- 배지를 붙이지 않으면 이름이 비어 있고 금액은 0이다.
    badge_name     varchar(50),
    badge_price    int          not null,
    quantity       int          not null,
    amount         int          not null,
    primary key (id),
    constraint fk_order_item_order foreign key (order_id) references orders (id)
);

create table order_status_change (
    id          bigint      not null auto_increment,
    order_id    bigint      not null,
    -- 주문을 만들 때는 비어 있다.
    from_status varchar(20),
    to_status   varchar(20) not null,
    reason      varchar(200),
    -- 시스템이 바꿨으면 비어 있다.
    member_id   bigint,
    created_at  datetime(6) not null,
    primary key (id),
    constraint fk_order_status_change_order foreign key (order_id) references orders (id)
);
