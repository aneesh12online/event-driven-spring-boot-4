create table if not exists trip_view (booking_id uuid primary key, traveller varchar(100) not null, city varchar(60) not null, status varchar(20) not null, version bigint not null);
