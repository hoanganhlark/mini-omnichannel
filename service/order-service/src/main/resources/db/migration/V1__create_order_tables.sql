create table orders (
    id bigserial primary key,
    order_number varchar(255) not null,
    status varchar(32) not null,
    total_amount numeric(19, 2) not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint uk_orders_order_number unique (order_number),
    constraint ck_orders_total_amount_non_negative check (total_amount >= 0)
);

create table order_item (
    id bigserial primary key,
    order_id bigint not null,
    product_code varchar(255) not null,
    quantity integer not null,
    unit_price numeric(19, 2) not null,
    constraint fk_order_item_order foreign key (order_id) references orders (id),
    constraint ck_order_item_quantity_positive check (quantity > 0),
    constraint ck_order_item_unit_price_non_negative check (unit_price >= 0)
);

create index idx_order_item_order_id on order_item (order_id);
