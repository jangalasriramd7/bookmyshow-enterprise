ALTER TABLE payment_attempt
    ADD COLUMN IF NOT EXISTS failure_code VARCHAR(80),
    ADD COLUMN IF NOT EXISTS failure_message TEXT,
    ADD COLUMN IF NOT EXISTS provider_idempotency_key VARCHAR(160),
    ADD COLUMN IF NOT EXISTS completed_at TIMESTAMPTZ;
CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_provider_idempotency
    ON payment_attempt(provider, provider_idempotency_key)
    WHERE provider_idempotency_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS payment_webhook_inbox (
    id UUID PRIMARY KEY,
    provider VARCHAR(40) NOT NULL,
    provider_event_id VARCHAR(180) NOT NULL,
    payment_id UUID,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    processed_at TIMESTAMPTZ,
    CONSTRAINT uq_provider_event UNIQUE(provider, provider_event_id)
);
CREATE INDEX IF NOT EXISTS idx_webhook_unprocessed
    ON payment_webhook_inbox(received_at) WHERE processed_at IS NULL;

ALTER TABLE outbox_event ADD COLUMN IF NOT EXISTS claimed_until TIMESTAMPTZ;
