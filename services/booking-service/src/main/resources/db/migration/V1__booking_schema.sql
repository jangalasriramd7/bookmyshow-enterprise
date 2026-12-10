CREATE TABLE booking (
    id UUID PRIMARY KEY,
    customer_id VARCHAR(120) NOT NULL,
    show_id BIGINT NOT NULL,
    seat_ids BIGINT[] NOT NULL,
    hold_id UUID NOT NULL,
    status VARCHAR(24) NOT NULL CHECK (status IN ('PENDING_PAYMENT','CONFIRMED','CANCELLED','EXPIRED')),
    total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
    currency CHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_booking_customer_created ON booking(customer_id, created_at DESC);
CREATE INDEX idx_booking_hold ON booking(hold_id);
CREATE TABLE outbox_event (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(80) NOT NULL,
    aggregate_id VARCHAR(120) NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    payload JSONB NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ,
    attempts INT NOT NULL DEFAULT 0
);
