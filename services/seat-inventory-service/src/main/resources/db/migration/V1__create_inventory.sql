CREATE TABLE show_seat_inventory (
    id BIGSERIAL PRIMARY KEY,
    show_id BIGINT NOT NULL,
    seat_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('AVAILABLE','HELD','BOOKED')),
    hold_id UUID,
    held_by VARCHAR(120),
    lock_expires_at TIMESTAMPTZ,
    booking_id UUID,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_show_seat UNIQUE (show_id, seat_id)
);
CREATE INDEX idx_inventory_show_status ON show_seat_inventory(show_id, status);
CREATE INDEX idx_inventory_expiry ON show_seat_inventory(lock_expires_at) WHERE status = 'HELD';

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
CREATE INDEX idx_outbox_unpublished ON outbox_event(occurred_at) WHERE published_at IS NULL;
