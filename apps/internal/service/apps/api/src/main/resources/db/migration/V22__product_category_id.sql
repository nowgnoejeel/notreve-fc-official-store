alter table product
    add column category_id bigint,
    -- 구분이 없는 상품은 비운다.
    add column audience varchar(20),
    add column clearance boolean not null default false;

-- 여러 분류에 속한 상품은 먼저 맞는 카테고리 하나로 옮긴다. ID는 V21에서 넣은 값이다.
update product p
set p.category_id = case
    when exists (select 1 from product_category c where c.product_id = p.id and c.category = 'KIT') then case
        -- Kits > Shirts
        when p.marking_price is not null
            or exists (select 1 from product_badge b where b.product_id = p.id) then 1
        -- Kits > Socks
        when not exists (select 1 from product_variant v where v.product_id = p.id and v.size <> 'ONE_SIZE') then 3
        -- Kits > Shorts
        else 2
    end
    -- Training > Tops
    when exists (select 1 from product_category c where c.product_id = p.id and c.category = 'TRAINING') then 4
    -- Retro > Shirts
    when exists (select 1 from product_category c where c.product_id = p.id and c.category = 'RETRO') then 14
    -- Accessories > Souvenirs
    when exists (select 1 from product_category c where c.product_id = p.id and c.category = 'ACCESSORY') then 23
    -- Clothing > T-Shirts
    else 7
end;

-- 대상이 여러 개면 하나로 정할 수 없으므로 비워 둔다.
update product p
    join (
        select product_id, min(category) as audience
        from product_category
        where category in ('MEN', 'WOMEN', 'KIDS')
        group by product_id
        having count(*) = 1
    ) single on single.product_id = p.id
set p.audience = single.audience;

update product p
    join product_category c on c.product_id = p.id and c.category = 'CLEARANCE'
set p.clearance = true
where p.sale_price is not null;

alter table product
    modify column category_id bigint not null,
    alter column clearance drop default,
    add index ix_product_category_status (category_id, status),
    add constraint fk_product_category foreign key (category_id) references category (id),
    add constraint ck_product_clearance check (not clearance or sale_price is not null);

drop table product_category;
