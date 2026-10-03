--liquibase formatted sql

--changeset ahmadk47:001-venue
CREATE TABLE venue (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(200) NOT NULL,
    city       VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE venue_section (
    id         BIGSERIAL PRIMARY KEY,
    venue_id   BIGINT       NOT NULL REFERENCES venue (id),
    name       VARCHAR(100) NOT NULL,
    price_tier VARCHAR(50)  NOT NULL
);

CREATE TABLE seat (
    id          BIGSERIAL PRIMARY KEY,
    section_id  BIGINT      NOT NULL REFERENCES venue_section (id),
    row_label   VARCHAR(10) NOT NULL,
    seat_number INT         NOT NULL,
    CONSTRAINT uq_seat UNIQUE (section_id, row_label, seat_number)
);

--changeset ahmadk47:002-event
CREATE TABLE event (
    id            BIGSERIAL PRIMARY KEY,
    venue_id      BIGINT       NOT NULL REFERENCES venue (id),
    name          VARCHAR(200) NOT NULL,
    starts_at     TIMESTAMPTZ  NOT NULL,
    sale_opens_at TIMESTAMPTZ  NOT NULL,
    status        VARCHAR(20)  NOT NULL
);

CREATE TABLE event_price (
    id         BIGSERIAL PRIMARY KEY,
    event_id   BIGINT         NOT NULL REFERENCES event (id),
    price_tier VARCHAR(50)    NOT NULL,
    amount     NUMERIC(12, 2) NOT NULL,
    currency   VARCHAR(3)     NOT NULL,
    CONSTRAINT uq_event_price UNIQUE (event_id, price_tier)
);

--changeset ahmadk47:003-order-and-seat
CREATE TABLE customer_order (
    id           BIGSERIAL PRIMARY KEY,
    event_id     BIGINT         NOT NULL REFERENCES event (id),
    customer_ref VARCHAR(100)   NOT NULL,
    status       VARCHAR(20)    NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    currency     VARCHAR(3)     NOT NULL,
    payment_ref  VARCHAR(100),
    created_at   TIMESTAMPTZ    NOT NULL,
    updated_at   TIMESTAMPTZ    NOT NULL
);

CREATE TABLE event_seat (
    id              BIGSERIAL PRIMARY KEY,
    event_id        BIGINT      NOT NULL REFERENCES event (id),
    seat_id         BIGINT      NOT NULL REFERENCES seat (id),
    status          VARCHAR(10) NOT NULL DEFAULT 'FREE',
    held_by         VARCHAR(100),
    hold_expires_at TIMESTAMPTZ,
    order_id        BIGINT REFERENCES customer_order (id),
    version         BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_event_seat UNIQUE (event_id, seat_id)
);

CREATE INDEX ix_event_seat_event_status ON event_seat (event_id, status);
CREATE INDEX ix_event_seat_hold_expiry ON event_seat (hold_expires_at) WHERE status = 'HELD';

CREATE TABLE order_item (
    id            BIGSERIAL PRIMARY KEY,
    order_id      BIGINT         NOT NULL REFERENCES customer_order (id),
    event_seat_id BIGINT         NOT NULL REFERENCES event_seat (id),
    price         NUMERIC(12, 2) NOT NULL
);

--changeset ahmadk47:004-integration
CREATE TABLE promo_code (
    id           BIGSERIAL PRIMARY KEY,
    event_id     BIGINT      NOT NULL REFERENCES event (id),
    code         VARCHAR(50) NOT NULL UNIQUE,
    discount_pct INT         NOT NULL,
    max_uses     INT         NOT NULL,
    used_count   INT         NOT NULL DEFAULT 0
);

CREATE TABLE integration_log (
    id          BIGSERIAL PRIMARY KEY,
    channel     VARCHAR(20)  NOT NULL,
    direction   VARCHAR(10)  NOT NULL,
    payload_ref VARCHAR(500),
    status      VARCHAR(20)  NOT NULL,
    error       TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
