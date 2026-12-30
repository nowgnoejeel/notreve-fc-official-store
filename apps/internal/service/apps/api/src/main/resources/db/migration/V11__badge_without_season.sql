alter table badge
    drop index uk_badge_season_name,
    drop column season,
    add constraint uk_badge_name unique (name);
