-- 배지 변경을 차례로 처리하기 위해 잠그는 행이다. 한 행만 둔다.
create table badge_list (
    id int not null,
    primary key (id),
    constraint ck_badge_list_single check (id = 1)
);

insert into badge_list (id) values (1);
