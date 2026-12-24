create table outbox (
    seq          bigserial primary key,
    id           uuid         not null unique,
    topic        varchar(100) not null,
    msg_key      varchar(100) not null,
    payload      text         not null,
    created_at   timestamptz  not null default now(),
    published_at timestamptz
);
