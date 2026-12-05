-- Demo users (see README). Passwords are BCrypt hashes of:
--   admin@ticketing.kz      Admin123!
--   organizer@ticketing.kz  Organizer123!   (owns the seeded events in event-service)
--   customer@ticketing.kz   Customer123!
INSERT INTO users (id, email, password_hash, full_name, role) VALUES
    ('33333333-3333-3333-3333-333333333333', 'admin@ticketing.kz',
     '$2a$10$XjiOjwKlPiRzy41teZU1tOP34hvTd8bqyn66wfKqy6cebTyPuw1HO', 'Demo Admin', 'ADMIN'),
    ('22222222-2222-2222-2222-222222222222', 'organizer@ticketing.kz',
     '$2a$10$GHp0f2mMD6tg8p67DXeClONe2//9TWUGSHFIbpl5D.l4rh2WuSpPi', 'Demo Organizer', 'ORGANIZER'),
    ('11111111-1111-1111-1111-111111111111', 'customer@ticketing.kz',
     '$2a$10$7DN7hpnCvfkQt73zeABD7.bL9Tzihd6Xss0e4arPWAu7.stg6gage', 'Demo Customer', 'CUSTOMER');
