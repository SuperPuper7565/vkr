CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE IF NOT EXISTS specialist (
    id bigint PRIMARY KEY,
    name text NOT NULL
);

CREATE TABLE IF NOT EXISTS client (
    id bigint PRIMARY KEY,
    name text NOT NULL
);

CREATE TABLE IF NOT EXISTS user_account (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username varchar(100) NOT NULL UNIQUE,
    password_hash varchar(100) NOT NULL,
    role varchar(32) NOT NULL,
    specialist_id bigint UNIQUE REFERENCES specialist(id),
    CHECK ((role = 'SPECIALIST') = (specialist_id IS NOT NULL))
);

CREATE TABLE IF NOT EXISTS regular_client (
    specialist_id bigint REFERENCES specialist(id),
    client_id bigint REFERENCES client(id),
    PRIMARY KEY (specialist_id, client_id)
);

CREATE TABLE IF NOT EXISTS slot (
    id bigint PRIMARY KEY,
    specialist_id bigint NOT NULL REFERENCES specialist(id),
    starts_at timestamp NOT NULL,
    ends_at timestamp NOT NULL,
    preferred boolean NOT NULL DEFAULT false,
    CHECK (starts_at < ends_at),
    EXCLUDE USING gist (specialist_id WITH =, tsrange(starts_at, ends_at, '[)') WITH &&)
);

CREATE TABLE IF NOT EXISTS confirmed_visit (
    slot_id bigint PRIMARY KEY REFERENCES slot(id),
    client_id bigint NOT NULL REFERENCES client(id)
);

CREATE TABLE IF NOT EXISTS unavailability (
    client_id bigint REFERENCES client(id),
    starts_at timestamp NOT NULL,
    ends_at timestamp NOT NULL,
    PRIMARY KEY (client_id, starts_at, ends_at),
    CHECK (starts_at < ends_at)
);

CREATE TABLE IF NOT EXISTS preference (
    client_id bigint REFERENCES client(id),
    slot_id bigint REFERENCES slot(id),
    PRIMARY KEY (client_id, slot_id)
);

CREATE TABLE IF NOT EXISTS draft (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    specialist_id bigint NOT NULL REFERENCES specialist(id),
    week_start date NOT NULL CHECK (EXTRACT(ISODOW FROM week_start) = 1),
    mode text NOT NULL CHECK (mode IN ('FREE', 'ASSIGN'))
);

CREATE TABLE IF NOT EXISTS draft_entry (
    draft_id bigint REFERENCES draft(id),
    slot_id bigint REFERENCES slot(id),
    client_id bigint REFERENCES client(id),
    PRIMARY KEY (draft_id, slot_id),
    UNIQUE (draft_id, client_id)
);
