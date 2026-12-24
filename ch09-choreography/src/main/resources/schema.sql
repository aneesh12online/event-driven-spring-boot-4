create table if not exists booking (id uuid primary key, traveller varchar(100) not null,
    status varchar(20) not null, reason varchar(200));
create table if not exists flight_seat (booking_id uuid primary key, status varchar(20) not null);
create table if not exists hotel_room (booking_id uuid primary key, status varchar(20) not null);
create table if not exists payment (booking_id uuid primary key, amount_cents bigint not null);
