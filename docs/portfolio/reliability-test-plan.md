# Reliability and test plan

## Correctness invariants

| ID | Invariant | Verification |
|---|---|---|
| INV-01 | At most one active hold owns a show/seat pair | Concurrent PostgreSQL integration test |
| INV-02 | A BOOKED seat cannot be held again | Repository integration test |
| INV-03 | A multi-seat hold is all-or-nothing | Force a later seat conflict and verify earlier update rolled back |
| INV-04 | Only the hold owner can confirm or release | API/security integration test |
| INV-05 | Expired holds cannot be confirmed | PostgreSQL time-boundary integration test |
| INV-06 | State and outbox event commit together | Transaction integration test |
| INV-07 | Duplicate event delivery does not repeat a state transition | Consumer idempotency test |
| INV-08 | Payment webhook signature is verified before processing | Existing HMAC verifier test plus controller test |
| INV-09 | Repeated payment idempotency key cannot create a second attempt | Payment repository integration test |
| INV-10 | A stale or ambiguous payment outcome is reconciled before compensation | Saga integration/contract test |

## Test layers

### Unit tests

Run deterministic business rules with Mockito and JUnit. No external services are required.

```bash
cd services/seat-inventory-service
mvn test
```

### PostgreSQL integration tests

Use a disposable PostgreSQL instance (prefer Testcontainers) to verify:
- Unique key behaviour.
- Atomic conditional updates under concurrent transactions.
- All-or-nothing multi-seat rollback.
- Hold expiry and confirmation boundary conditions.
- Outbox transaction atomicity and lease claiming.

These tests are not replaced by mocked repository tests.

### Contract and workflow tests

Verify booking-to-inventory and payment-to-booking API contracts, including authentication claims, timeout behaviour, duplicate events, provider webhook retries and compensation paths.

### Performance tests

Run k6 only against an isolated non-production environment:
- **Independent-seat throughput:** each VU uses a distinct seat.
- **Same-seat contention:** all VUs compete for one seat; one current owner should win and other attempts should receive the documented conflict response.
- **Mixed workload:** seat-map reads, holds, releases and booking requests with a realistic distribution.

## Failure-injection scenarios

1. Kill the outbox relay after Kafka acknowledgement but before setting `published_at`. Confirm duplicate delivery is harmless.
2. Pause Kafka and verify outbox rows remain durable and are retried after recovery.
3. Make the payment provider time out after accepting a request. Reconcile with the same idempotency key instead of blindly creating a new charge.
4. Expire a hold between payment authorization and seat confirmation. Verify the Saga enters a compensation/reconciliation state.
5. Restart a service during a Saga step. Confirm the durable Saga resumes safely.
6. Exhaust the DB connection pool in a test environment. Confirm bounded request timeouts and useful telemetry.

## Observability signals

Track:
- Hold attempts, successful holds and conflicts.
- Hold confirmation/release outcomes.
- Booking and payment Saga age by state.
- Outbox unpublished count, oldest-event age, retry attempts and publish failures.
- Kafka consumer lag and duplicate-event count.
- HTTP p50/p95/p99, error rate and saturation.
- Hikari active, idle, pending connections and acquisition timeouts.
- PostgreSQL lock waits, deadlocks and slow queries.

Avoid customer IDs, payment credentials and raw tokens in metric labels or logs.
