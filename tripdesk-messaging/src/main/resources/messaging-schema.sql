create table if not exists outbox (
    seq          bigserial primary key,
    id           uuid         not null unique,
    topic        varchar(100) not null,
    msg_key      varchar(100) not null,
    payload      text         not null,
    created_at   timestamptz  not null default now(),
    published_at timestamptz
);
create index if not exists outbox_unpublished on outbox (seq)
    where published_at is null;

create table if not exists inbox (
    consumer   varchar(60) not null,
    message_id uuid        not null,
    handled_at timestamptz not null default now(),
    primary key (consumer, message_id)
);
