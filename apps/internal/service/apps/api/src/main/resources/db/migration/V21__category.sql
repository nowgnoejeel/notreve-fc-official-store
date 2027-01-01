create table category (
    id             bigint      not null auto_increment,
    category_group varchar(20) not null,
    name           varchar(50) not null,
    -- 상품에 적용할 규칙을 정한다. 만든 뒤에는 바꾸지 않는다.
    product_type   varchar(20) not null,
    sort_order     int         not null,
    primary key (id),
    constraint uk_category_group_name unique (category_group, name)
);

-- 카테고리 변경을 차례로 처리하기 위해 잠그는 행이다. 한 행만 둔다.
create table category_list (
    id int not null,
    primary key (id),
    constraint ck_category_list_single check (id = 1)
);

insert into category_list (id) values (1);

insert into category (id, category_group, name, product_type, sort_order) values
    (1, 'KITS', 'Shirts', 'KIT_SHIRT', 0),
    (2, 'KITS', 'Shorts', 'KIT_OTHER', 1),
    (3, 'KITS', 'Socks', 'KIT_OTHER', 2),
    (4, 'TRAINING', 'Tops', 'GENERAL', 0),
    (5, 'TRAINING', 'Jackets', 'GENERAL', 1),
    (6, 'TRAINING', 'Trousers & Shorts', 'GENERAL', 2),
    (7, 'CLOTHING', 'T-Shirts', 'GENERAL', 0),
    (8, 'CLOTHING', 'Polo Shirts', 'GENERAL', 1),
    (9, 'CLOTHING', 'Hoodies & Sweatshirts', 'GENERAL', 2),
    (10, 'CLOTHING', 'Jackets & Coats', 'GENERAL', 3),
    (11, 'CLOTHING', 'Tracksuits', 'GENERAL', 4),
    (12, 'CLOTHING', 'Trousers & Shorts', 'GENERAL', 5),
    (13, 'CLOTHING', 'Nightwear & Underwear', 'GENERAL', 6),
    (14, 'RETRO', 'Shirts', 'GENERAL', 0),
    (15, 'RETRO', 'Clothing', 'GENERAL', 1),
    (16, 'ACCESSORIES', 'Headwear', 'GENERAL', 0),
    (17, 'ACCESSORIES', 'Scarves & Gloves', 'GENERAL', 1),
    (18, 'ACCESSORIES', 'Bags & Wallets', 'GENERAL', 2),
    (19, 'ACCESSORIES', 'Jewellery & Watches', 'GENERAL', 3),
    (20, 'ACCESSORIES', 'Mugs & Glassware', 'GENERAL', 4),
    (21, 'ACCESSORIES', 'Home & Office', 'GENERAL', 5),
    (22, 'ACCESSORIES', 'Toys & Games', 'GENERAL', 6),
    (23, 'ACCESSORIES', 'Souvenirs', 'GENERAL', 7),
    (24, 'ACCESSORIES', 'Collectibles & Memorabilia', 'GENERAL', 8),
    (25, 'ACCESSORIES', 'Footballs & Equipment', 'GENERAL', 9),
    (26, 'ACCESSORIES', 'Pet Accessories', 'GENERAL', 10);
