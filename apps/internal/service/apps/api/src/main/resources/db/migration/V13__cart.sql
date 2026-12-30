-- 장바구니를 회원별로 잠그기 위한 행이다. 처음 담을 때 만든다.
create table cart (
    member_id bigint not null,
    primary key (member_id)
);

create table cart_item (
    id             bigint      not null auto_increment,
    member_id      bigint      not null,
    variant_id     bigint      not null,
    -- 직접 입력한 마킹이면 비어 있다.
    player_id      bigint,
    -- 담을 때의 이름과 번호. 마킹하지 않으면 둘 다 비어 있다.
    marking_name   varchar(20),
    marking_number int,
    badge_id       bigint,
    quantity       int         not null,
    created_at     datetime(6) not null,
    primary key (id),
    constraint fk_cart_item_cart foreign key (member_id) references cart (member_id),
    index ix_cart_item_member (member_id, id)
);
