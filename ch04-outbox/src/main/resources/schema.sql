create table if not exists booking (id uuid primary key, traveller varchar(100) not null, amount_cents bigint not null, status varchar(20) not null);
