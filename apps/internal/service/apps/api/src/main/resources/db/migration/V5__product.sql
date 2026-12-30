create table product (
    id            bigint        not null auto_increment,
    name          varchar(100)  not null,
    description   varchar(2000) not null,
    -- 금액은 모두 펜스 단위다.
    price         int           not null,
    sale_price    int,
    -- 가격순 정렬에 인덱스를 쓰도록 실제 판매가를 저장해 둔다.
    selling_price int generated always as (coalesce(sale_price, price)) stored not null,
    status        varchar(20)   not null,
    season        varchar(7),
    kit_type      varchar(20),
    marking_price int,
    created_at    datetime(6)   not null,
    primary key (id),
    constraint ck_product_sale_price check (sale_price < price),
    index ix_product_status_selling_price (status, selling_price)
);

create table product_category (
    product_id bigint      not null,
    category   varchar(20) not null,
    primary key (product_id, category),
    constraint fk_product_category_product foreign key (product_id) references product (id),
    index ix_product_category_category (category, product_id)
);

create table product_variant (
    id         bigint      not null auto_increment,
    product_id bigint      not null,
    size       varchar(20) not null,
    primary key (id),
    constraint uk_product_variant_size unique (product_id, size),
    constraint fk_product_variant_product foreign key (product_id) references product (id)
);
