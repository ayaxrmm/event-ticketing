INSERT INTO bookings (
    id, user_id, event_id, total_amount,
    currency, status, cancellation_reason,
    payment_id, created_at, updated_at, version
)
VALUES
(
    'b0000000-0000-0000-0000-000000000001',
    '11111111-1111-1111-1111-111111111111',
    1, 50000.00,
    'KZT', 'CANCELLED', 'PAYMENT_FAILED',
    NULL, NOW(), NOW(), 0
),
(
    'b0000000-0000-0000-0000-000000000002',
    '11111111-1111-1111-1111-111111111111',
    1, 100000.00,
    'KZT', 'CANCELLED', 'PAYMENT_FAILED',
    NULL, NOW(), NOW(), 0
);

INSERT INTO booking_seats (booking_id, seat_id)
VALUES
('b0000000-0000-0000-0000-000000000001', 1),
('b0000000-0000-0000-0000-000000000002', 1),
('b0000000-0000-0000-0000-000000000002', 2);
