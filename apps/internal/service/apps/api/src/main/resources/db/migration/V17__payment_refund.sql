-- 결제 하나는 승인된 금액 전액을 한 번만 환불한다.
create table payment_refund (
    id              bigint       not null auto_increment,
    payment_id      bigint       not null,
    -- 결제사에 보내는 환불 번호. 같은 번호로 다시 요청해도 한 번만 환불된다.
    reference       varchar(36)  not null,
    -- 펜스 단위다.
    amount          int          not null,
    reason          varchar(200) not null,
    status          varchar(20)  not null,
    attempts        int          not null,
    -- 다음에 환불을 요청할 시각. 완료했거나 더 시도하지 않으면 비어 있다.
    next_attempt_at datetime(6),
    created_at      datetime(6)  not null,
    completed_at    datetime(6),
    primary key (id),
    constraint uk_payment_refund_payment unique (payment_id),
    constraint uk_payment_refund_reference unique (reference),
    constraint fk_payment_refund_payment foreign key (payment_id) references payment (id),
    index ix_payment_refund_status_next_attempt_at (status, next_attempt_at)
);
