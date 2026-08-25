create table notification (
    id bigserial primary key,
    order_number varchar(255) not null,
    type varchar(64) not null,
    status varchar(32) not null,
    message varchar(255) not null,
    created_at timestamp with time zone not null
);

create index idx_notification_order_number on notification (order_number);
