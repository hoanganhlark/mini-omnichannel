truncate table processed_event, notification restart identity cascade;

insert into notification (order_number, type, status, message, created_at)
values
    ('ORD-SEED-CONFIRMED-001', 'ORDER_CONFIRMED', 'SENT', 'Order confirmed', '2026-08-26 00:02:30+00'),
    ('ORD-SEED-REJECTED-001', 'ORDER_REJECTED', 'SENT', 'Order rejected', '2026-08-26 00:04:30+00'),
    ('ORD-SEED-CANCELLED-001', 'ORDER_CANCELLED', 'SENT', 'Order cancelled', '2026-08-26 00:06:30+00');
