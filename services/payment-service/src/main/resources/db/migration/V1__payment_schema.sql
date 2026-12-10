CREATE TABLE payment_attempt (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL,
    customer_id VARCHAR(120) NOT NULL,
    idempotency_key VARCHAR(160) NOT NULL UNIQUE,
    request_hash VARCHAR(128) NOT NULL,
    provider VARCHAR(40) NOT NULL,
    provider_reference VARCHAR(160),
    status VARCHAR(24) NOT NULL CHECK (status IN ('CREATED','PENDING','AUTHORIZED','CAPTURED','FAILED','REFUNDED')),
    amount NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    currency CHAR(3) NOT NULL,
    response JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_payment_booking ON payment_attempt(booking_id);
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
