create table if not exists booking (id uuid primary key, traveller varchar(100) not null,
    city varchar(60) not null, amount_cents bigint not null, status varchar(20) not null);
create or replace view city_summary as
    select city, count(*) as trips, sum(amount_cents) as total_cents
    from booking where status <> 'CANCELLED' group by city;
