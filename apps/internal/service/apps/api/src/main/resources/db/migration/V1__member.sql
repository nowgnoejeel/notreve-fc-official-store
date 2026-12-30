create table member (
    id            bigint       not null auto_increment,
    -- 대소문자는 앱에서 소문자로 맞추므로 저장된 값 그대로 비교한다.
    email         varchar(254) collate utf8mb4_0900_as_cs not null,
    password_hash varchar(100) not null,
    name          varchar(50)  not null,
    role          varchar(20)  not null,
    created_at    datetime(6)  not null,
    primary key (id),
    constraint uk_member_email unique (email)
);
