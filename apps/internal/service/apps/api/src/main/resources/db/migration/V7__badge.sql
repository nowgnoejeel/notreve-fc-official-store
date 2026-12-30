create table badge (
    id     bigint      not null auto_increment,
    season varchar(7)  not null,
    name   varchar(50) not null,
    price  int         not null,
    primary key (id),
    constraint uk_badge_season_name unique (season, name)
);

create table product_badge (
    product_id bigint not null,
    badge_id   bigint not null,
    primary key (product_id, badge_id),
    constraint fk_product_badge_product foreign key (product_id) references product (id),
    constraint fk_product_badge_badge foreign key (badge_id) references badge (id)
);
