-- Demo data: one successful payment and one declined payment of the seeded customer.
-- user_id 33333333-... must match customer@ticketing.kz in identity-service.

INSERT INTO payments (id, booking_id, user_id, event_id, amount, currency, card_last4, status,
                      failure_reason, created_at, updated_at)
VALUES ('aaaaaaaa-0000-0000-0000-000000000001', 'bbbbbbbb-0000-0000-0000-000000000001',
        '33333333-3333-3333-3333-333333333333', 1, 100000.00, 'KZT', '4242', 'COMPLETED',
        NULL, now(), now()),
       ('aaaaaaaa-0000-0000-0000-000000000002', 'bbbbbbbb-0000-0000-0000-000000000002',
        '33333333-3333-3333-3333-333333333333', 1, 15000.00, 'KZT', '0002', 'FAILED',
        'Card declined', now(), now());

INSERT INTO payment_attempts (payment_id, attempt_number, type, outcome, provider, message, attempted_at)
VALUES ('aaaaaaaa-0000-0000-0000-000000000001', 1, 'CHARGE', 'SUCCEEDED', 'STUB', 'Approved', now()),
       ('aaaaaaaa-0000-0000-0000-000000000002', 1, 'CHARGE', 'DECLINED', 'STUB', 'Card declined', now());
