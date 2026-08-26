truncate table processed_event, outbox_event, product_stock restart identity cascade;

insert into product_stock (product_code, product_name, available_quantity, created_at, updated_at)
values
    ('IPHONE-15', 'iPhone 15', 25, '2026-08-26 00:00:00+00', '2026-08-26 00:00:00+00'),
    ('AIRPODS-PRO', 'AirPods Pro', 8, '2026-08-26 00:00:00+00', '2026-08-26 00:00:00+00'),
    ('MACBOOK-AIR', 'MacBook Air', 3, '2026-08-26 00:00:00+00', '2026-08-26 00:00:00+00'),
    ('SAMSUNG-S24', 'Samsung Galaxy S24', 0, '2026-08-26 00:00:00+00', '2026-08-26 00:00:00+00'),
    ('SKU-DELETED-DEMO', 'Deleted Demo Product', 1, '2026-08-26 00:00:00+00', '2026-08-26 00:00:00+00');
