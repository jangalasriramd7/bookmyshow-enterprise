# Phase 3: Payment, idempotency and provider integration

## Implemented
- Payment attempt creation with required `Idempotency-Key`.
- Canonical request SHA-256 fingerprint; reusing a key with a different request returns HTTP 409.
- Database uniqueness on idempotency key and provider idempotency key.
- Provider adapter interface (`PaymentGateway`) and deterministic local `STUB` adapter.
- Provider lookup before retrying initiation, using the same provider idempotency key.
- Payment state transitions for pending, captured, failed and refunded.
- HMAC-SHA256 webhook signature verification using `X-Provider-Signature` (hex or `sha256=hex`).
- Webhook inbox with atomic `ON CONFLICT DO NOTHING` claim to deduplicate concurrent deliveries.
- Payment state update and payment outbox event in the same PostgreSQL transaction.
- Payment Outbox relay to Kafka topic `payment.events`.
- Booking Service Kafka consumer maps `PaymentCaptured`/`PaymentFailed` to Saga outcomes.
- Refund endpoint and Kubernetes/CI foundations.
- Resilience4j circuit breaker around provider initiation/lookup.

## API

Create payment:
```bash
curl -X POST http://localhost:8083/api/v1/payments \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: booking-UUID-payment-1' \
  -d '{
    "bookingId":"BOOKING_UUID",
    "customerId":"customer-7",
    "amount":650.00,
    "currency":"INR",
    "provider":"STUB"
  }'
```

Webhook body:
```json
{
  "eventId":"provider-event-1001",
  "paymentId":"PAYMENT_UUID",
  "status":"CAPTURED",
  "providerReference":"provider-ref-1001"
}
```
Signature is HMAC-SHA256 of the exact raw request body using `PAYMENT_WEBHOOK_SECRET`, supplied as `X-Provider-Signature` (hex encoded). Generate a local test signature with:

```bash
python -c 'import hmac,hashlib; body=b\'{"eventId":"provider-event-1001","paymentId":"PAYMENT_UUID","status":"CAPTURED","providerReference":"provider-ref-1001"}\'; print(hmac.new(b"local-dev-webhook-secret-change-me",body,hashlib.sha256).hexdigest())'
```

Send that exact one-line JSON body and generated signature. Any whitespace/body change changes the signature.

## Run
Start shared dependencies, then run seat inventory, booking and payment services:
```bash
cd services/payment-service
mvn spring-boot:run
```

## Production caveats
- `STUB` is a local simulator, not a real payment processor.
- Real provider adapters must pass the same idempotency key to the gateway and support querying transaction status after timeouts.
- The webhook secret must be stored in AWS Secrets Manager and rotated; use provider-specific signing rules and timestamp/replay windows where supported.
- Refund provider calls must be moved outside long-running DB transactions and use a durable refund command/state machine for production.
- The current circuit breaker protects provider initiation/lookup. Add provider-specific bulkheads, rate limits, timeout policies and alerting.
- Booking event consumers need a durable inbox/deduplication table and retry/DLQ policy before high-volume production.
- The booking workflow must reconcile the case where payment is captured but seat confirmation fails; refund/void is a required compensating action.
