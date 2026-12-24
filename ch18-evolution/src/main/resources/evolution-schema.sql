create table if not exists snapshot (
    stream_id varchar(100) primary key,
    version   int          not null,
    shape     int          not null,
    data      jsonb        not null
);
create table if not exists subject_key (
    subject_id varchar(100) primary key,
    secret     bytea        not null
);
