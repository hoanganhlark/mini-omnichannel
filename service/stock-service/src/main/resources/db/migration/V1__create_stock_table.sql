create table product_stock (
    id bigserial primary key,
    product_code varchar(255) not null,
    product_name varchar(255) not null,
    available_quantity integer not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint uk_product_stock_product_code unique (product_code),
    constraint ck_product_stock_available_quantity_non_negative check (available_quantity >= 0)
);
