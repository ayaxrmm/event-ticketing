INSERT INTO events (organizer_id, title, description, category, venue, city, starts_at, ends_at, status, created_at)
VALUES ('22222222-2222-2222-2222-222222222222', 'Kairat Nurtas Live', 'Big concert of the year', 'CONCERT',
        'Almaty Arena', 'Almaty', '2027-03-10 14:00:00+00', '2027-03-10 17:00:00+00', 'PUBLISHED', now()),
       ('22222222-2222-2222-2222-222222222222', 'Spring Boot Conf KZ', 'Talks about microservices', 'CONFERENCE',
        'Astana Hub', 'Astana', '2027-04-20 04:00:00+00', '2027-04-20 12:00:00+00', 'DRAFT', now());

INSERT INTO seats (event_id, section, row_label, seat_number, price_amount, price_currency, status)
SELECT 1, 'VIP', chr(64 + r), n, 50000.00, 'KZT', 'AVAILABLE'
FROM generate_series(1, 2) AS r, generate_series(1, 10) AS n;

INSERT INTO seats (event_id, section, row_label, seat_number, price_amount, price_currency, status)
SELECT 1, 'STANDARD', chr(64 + r), n, 15000.00, 'KZT', 'AVAILABLE'
FROM generate_series(1, 5) AS r, generate_series(1, 20) AS n;
