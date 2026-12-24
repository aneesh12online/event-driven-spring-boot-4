create table if not exists hotel_reservation (booking_id uuid primary key, nights int not null);
create table if not exists room_counter (hotel varchar(40) primary key, free int not null);
insert into room_counter values ('central', 100) on conflict do nothing;
create table if not exists idempotency_key (key varchar(80) primary key, response varchar(100) not null);
