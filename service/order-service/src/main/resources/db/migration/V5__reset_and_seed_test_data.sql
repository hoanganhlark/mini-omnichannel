truncate table processed_event, outbox_event, order_item, orders restart identity cascade;

insert into orders (id, order_number, status, total_amount, cancellation_requested, created_at, updated_at)
values
    (1, 'ORD-SEED-PENDING-001', 'PENDING', 799.00, false, '2026-08-26 00:00:00+00', '2026-08-26 00:00:00+00'),
    (2, 'ORD-SEED-CONFIRMED-001', 'CONFIRMED', 498.00, false, '2026-08-26 00:01:00+00', '2026-08-26 00:02:00+00'),
    (3, 'ORD-SEED-REJECTED-001', 'REJECTED', 899.00, false, '2026-08-26 00:03:00+00', '2026-08-26 00:04:00+00'),
    (4, 'ORD-SEED-CANCELLED-001', 'CANCELLED', 1199.00, true, '2026-08-26 00:05:00+00', '2026-08-26 00:06:00+00');

insert into order_item (order_id, product_code, quantity, unit_price)
values
    (1, 'IPHONE-15', 1, 799.00),
    (2, 'AIRPODS-PRO', 2, 249.00),
    (3, 'SAMSUNG-S24', 1, 899.00),
    (4, 'MACBOOK-AIR', 1, 1199.00);

select setval('orders_id_seq', (select max(id) from orders));
select setval('order_item_id_seq', (select max(id) from order_item));
