-- 선수 변경을 차례로 처리하기 위해 잠그는 행이다. 한 행만 둔다.
create table player_roster (
    id int not null,
    primary key (id),
    constraint ck_player_roster_single check (id = 1)
);

insert into player_roster (id) values (1);
