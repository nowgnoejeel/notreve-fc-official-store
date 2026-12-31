-- 보낼 메일. 주문과 같은 트랜잭션에서 저장하고 별도 작업이 보낸다. 주문은 다른 모듈의 테이블이라 외래 키를 두지 않는다.
create table email (
    id              bigint       not null auto_increment,
    order_id        bigint       not null,
    type            varchar(20)  not null,
    recipient       varchar(254) not null,
    subject         varchar(200) not null,
    body            text         not null,
    status          varchar(20)  not null,
    attempts        int          not null,
    -- 다음에 보낼 시각. 보냈거나 더 시도하지 않으면 비어 있다.
    next_attempt_at datetime(6),
    created_at      datetime(6)  not null,
    sent_at         datetime(6),
    primary key (id),
    constraint uk_email_order_type unique (order_id, type),
    index ix_email_status_next_attempt_at (status, next_attempt_at)
);
