-- 발송한 주문의 송장. 주문은 다른 모듈의 테이블이라 외래 키를 두지 않는다.
create table shipment (
    id              bigint      not null auto_increment,
    order_id        bigint      not null,
    carrier         varchar(50) not null,
    tracking_number varchar(50) not null,
    shipped_at      datetime(6) not null,
    -- 배송이 끝나지 않았으면 비어 있다.
    delivered_at    datetime(6),
    primary key (id),
    constraint uk_shipment_order unique (order_id)
);
