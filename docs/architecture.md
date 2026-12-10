# Architecture and core invariants

## Service ownership
| Service | Owns | Primary storage |
|---|---|---|
| Identity | accounts, roles, sessions | PostgreSQL |
| Movie Catalog | movies, languages, genres, media metadata | MongoDB |
| Theatre | venues, screens, seat layouts | PostgreSQL |
| Show | show schedules, show-level pricing | PostgreSQL |
| Seat Inventory | per-show seat state and temporary holds | PostgreSQL |
| Booking | booking aggregate and lifecycle | PostgreSQL |
| Payment | payment attempts, provider references, idempotency keys | PostgreSQL |
| Search Read Model | denormalized discovery documents | MongoDB |
| Notification | delivery attempts and templates | PostgreSQL |

Each service owns its data. Other services integrate through APIs/events, never by writing another service's tables.

## Booking invariants
1. At most one active owner may hold a `(show_id, seat_id)` at a time.
2. A confirmed seat cannot be held again.
3. A multi-seat hold is all-or-nothing.
4. A hold expires at the database timestamp stored in `lock_expires_at`.
5. Booking confirmation is allowed only for the current holder and an unexpired hold.
6. Every payment command has a unique idempotency key.
7. State change and its outbox event are committed in one local database transaction.
8. Kafka consumers deduplicate by immutable event ID.
9. Read projections may be stale; all writes validate against the owning service's transactional store.

## Seat concurrency strategy
The first implementation uses PostgreSQL atomic conditional updates and a unique `(show_id, seat_id)` key. Updates execute in a deterministic seat order inside one transaction. If any seat cannot be acquired, an exception rolls back all earlier updates. This avoids relying on a distributed lock for correctness.

Redis may later reduce read load and support short-lived request coordination, but it is not authoritative for inventory.

## Booking Saga (target)
`HOLD_SEATS -> CREATE_PENDING_BOOKING -> AUTHORIZE/CAPTURE_PAYMENT -> CONFIRM_SEATS -> CONFIRM_BOOKING -> NOTIFY`

Compensations:
- payment failure: cancel pending booking and release seats
- seat confirmation failure after capture: refund/void payment and cancel booking
- timeout: query provider using the same provider idempotency key before retrying
- notification failure: retry independently; do not roll back a paid booking

Use an orchestrated Saga for this workflow. Each step has a durable state, retry policy, timeout, and compensation.

## CQRS
Transactional write models live in the owning PostgreSQL service. Kafka events update read projections in MongoDB. Search/listing endpoints query projections. Seat selection can use a cached read model for display, but the hold endpoint revalidates in PostgreSQL.

## Resilience
- Circuit breakers around payment, SMS, email and other remote dependencies
- Bounded retries with exponential backoff and jitter; retry only transient failures
- Bulkheads and explicit timeouts
- Kafka retry topics / DLQ for poison messages
- Kubernetes readiness/liveness probes and graceful shutdown
- Rate limiting at ingress/API gateway
