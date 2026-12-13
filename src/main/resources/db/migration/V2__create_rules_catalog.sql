create table rule_import_runs (
    id bigserial primary key,
    game_system varchar(32) not null,
    source_name varchar(128) not null,
    source_version varchar(128) not null,
    status varchar(16) not null
        constraint chk_rule_import_runs_status check (status in ('RUNNING', 'SUCCESS', 'FAILED')),
    synced_at timestamp with time zone not null default current_timestamp,
    item_count integer,
    error_message varchar(1024)
);

create table rule_entries (
    id bigserial primary key,
    game_system varchar(32) not null,
    entry_type varchar(64) not null,
    canonical_key varchar(256) not null,
    title varchar(256) not null,
    normalized_title varchar(256) not null,
    aliases text[] not null default '{}',
    summary_text text not null,
    raw_payload jsonb not null,
    source_citation varchar(512) not null,
    import_run_id bigint not null references rule_import_runs (id),
    constraint uq_rule_entries_system_key unique (game_system, canonical_key)
);

create index idx_rule_entries_system_normalized_title
    on rule_entries (game_system, normalized_title);

create index idx_rule_entries_aliases_gin
    on rule_entries using gin (aliases);
