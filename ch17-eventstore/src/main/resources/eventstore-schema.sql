create table if not exists events (
    global_seq  bigserial    primary key,
    stream_id   varchar(100) not null,
    version     int          not null,
    type        varchar(80)  not null,
    schema      int          not null,
    data        jsonb        not null,
    recorded_at timestamptz  not null default now(),
    unique (stream_id, version)
);
create table if not exists checkpoint (
    subscriber varchar(60) primary key,
    position   bigint      not null
);
