create table processed_event (
    event_id uuid primary key,
    event_type varchar(128) not null,
    processed_at timestamp with time zone not null
);

