-- 가장 최근 시즌의 선수만 현재 선수로 남긴다.
delete from player
where season < (select latest from (select max(season) as latest from player) as current_season);

alter table player
    drop index uk_player_season_number,
    drop column season,
    add constraint uk_player_number unique (number);
