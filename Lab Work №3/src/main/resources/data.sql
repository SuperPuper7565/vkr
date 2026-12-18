INSERT INTO specialist (id, name) VALUES (1, 'Юрий'), (2, 'Алексей')
ON CONFLICT DO NOTHING;

INSERT INTO client (id, name) VALUES (11, 'Анна'), (12, 'Егор'), (13, 'Мария'), (14, 'Иван')
ON CONFLICT DO NOTHING;

INSERT INTO regular_client (specialist_id, client_id) VALUES (1, 11), (1, 12), (1, 13)
ON CONFLICT DO NOTHING;

INSERT INTO slot (id, specialist_id, starts_at, ends_at, preferred) VALUES
    (101, 1, '2027-01-11 10:00', '2027-01-11 11:00', false),
    (102, 1, '2027-01-11 11:00', '2027-01-11 12:00', false),
    (103, 1, '2027-01-11 12:00', '2027-01-11 13:00', false),
    (104, 1, '2027-01-11 13:00', '2027-01-11 14:00', true),
    (201, 2, '2027-01-11 11:00', '2027-01-11 12:00', false)
ON CONFLICT DO NOTHING;

INSERT INTO confirmed_visit (slot_id, client_id) VALUES (103, 14), (201, 12)
ON CONFLICT DO NOTHING;

INSERT INTO unavailability (client_id, starts_at, ends_at)
VALUES (12, '2027-01-11 13:00', '2027-01-11 14:00')
ON CONFLICT DO NOTHING;

INSERT INTO preference (client_id, slot_id) VALUES (11, 101), (13, 104)
ON CONFLICT DO NOTHING;
