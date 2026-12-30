create table member_address (
    id           bigint       not null auto_increment,
    member_id    bigint       not null,
    recipient    varchar(100) not null,
    phone        varchar(30)  not null,
    country_code varchar(2)   not null,
    address1     varchar(255) not null,
    address2     varchar(255),
    city         varchar(100) not null,
    state        varchar(100),
    postal_code  varchar(20),
    created_at   datetime(6)  not null,
    primary key (id),
    constraint fk_member_address_member foreign key (member_id) references member (id)
);

-- 기본 배송지가 항상 최대 1개가 되도록 배송지가 아닌 회원에 저장한다.
alter table member
    add column default_address_id bigint,
    add constraint fk_member_default_address foreign key (default_address_id) references member_address (id);
