-- 사람이 확인해야 하는 결제. 같은 문제가 다시 생기면 행을 더하지 않고 닫힌 항목을 다시 연다.
create table payment_review (
    id          bigint      not null auto_increment,
    payment_id  bigint      not null,
    type        varchar(20) not null,
    created_at  datetime(6) not null,
    -- 아직 닫지 않았으면 비어 있다.
    resolved_at datetime(6),
    -- 닫은 관리자. 문제가 풀려 시스템이 닫았으면 비어 있다.
    resolved_by bigint,
    note        varchar(200),
    primary key (id),
    constraint uk_payment_review_payment_type unique (payment_id, type),
    constraint fk_payment_review_payment foreign key (payment_id) references payment (id),
    index ix_payment_review_resolved_at (resolved_at, id)
);
