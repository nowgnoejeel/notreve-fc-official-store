create table player (
    id     bigint      not null auto_increment,
    season varchar(7)  not null,
    name   varchar(20) not null,
    number int         not null,
    primary key (id),
    constraint uk_player_season_number unique (season, number)
);
