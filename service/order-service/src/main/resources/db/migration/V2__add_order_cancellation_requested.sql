alter table orders
    add column cancellation_requested boolean not null default false;
