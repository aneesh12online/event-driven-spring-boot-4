create table if not exists saga (id uuid primary key, state varchar(30) not null,
    amount_cents bigint not null, attempts int not null,
    deadline timestamptz not null, version int not null);
