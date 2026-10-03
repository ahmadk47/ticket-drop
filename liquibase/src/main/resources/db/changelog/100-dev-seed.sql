--liquibase formatted sql

--changeset ahmadk47:100-dev-seed context:dev
INSERT INTO venue (id, name, city) VALUES (1, 'Amman Arena', 'Amman');
INSERT INTO venue_section (id, venue_id, name, price_tier) VALUES (1, 1, 'VIP', 'VIP'), (2, 1, 'Floor', 'STANDARD');

INSERT INTO seat (section_id, row_label, seat_number)
SELECT s.id, chr(64 + r), n
FROM venue_section s
         CROSS JOIN generate_series(1, 10) AS r
         CROSS JOIN generate_series(1, 20) AS n
ORDER BY s.id, r, n;

INSERT INTO event (id, venue_id, name, starts_at, sale_opens_at, status)
VALUES (1, 1, 'Launch Night', now() + INTERVAL '30 days', now() - INTERVAL '1 hour', 'ON_SALE');

INSERT INTO event_price (event_id, price_tier, amount, currency)
VALUES (1, 'VIP', 150.00, 'JOD'), (1, 'STANDARD', 50.00, 'JOD');

INSERT INTO event_seat (event_id, seat_id)
SELECT 1, id FROM seat ORDER BY id;

SELECT setval('venue_id_seq', 1);
SELECT setval('venue_section_id_seq', 2);
SELECT setval('event_id_seq', 1);
