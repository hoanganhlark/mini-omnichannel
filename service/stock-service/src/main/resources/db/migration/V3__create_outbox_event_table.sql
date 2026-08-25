create table outbox_event (
    id uuid primary key,
    aggregate_type varchar(128) not null,
    aggregate_id varchar(128) not null,
    event_type varchar(128) not null,
    topic varchar(255) not null,
    message_key varchar(255) not null,
    payload text not null,
    correlation_id uuid not null,
    status varchar(32) not null,
    attempt_count integer not null,
    next_attempt_at timestamp with time zone not null,
    created_at timestamp with time zone not null,
    published_at timestamp with time zone,
    last_error text
);

create index idx_outbox_event_publishable
    on outbox_event (status, next_attempt_at, created_at);

