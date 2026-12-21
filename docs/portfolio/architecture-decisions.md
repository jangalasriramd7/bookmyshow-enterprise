# Architecture decisions

## ADR-001: PostgreSQL is the authority for seat ownership

**Status:** Accepted

**Context**

A show may have a high-demand on-sale window where many customers attempt to hold the same seats concurrently. A cache or distributed lock must not become the final authority for whether a seat is available.

**Decision**

Use a unique constraint on `(show_id, seat_id)` and an atomic conditional SQL update. A seat can transition to HELD only when it is AVAILABLE or its previous hold has expired. Confirmation requires the same hold owner and an unexpired hold.

**Consequences**

- Competing updates serialize at the database row boundary.
- A successful update count of one is the acquisition result; zero means the seat was unavailable.
- Multi-seat requests run in one transaction and sort seat IDs to reduce inconsistent lock ordering.
- Redis can accelerate read paths or coordinate ephemeral concerns, but it cannot authorize a booking.
- The database transaction must be tested with real PostgreSQL; mocks cannot prove rollback or lock behaviour.

## ADR-002: Multi-seat holds are all-or-nothing

**Status:** Accepted

The service updates each requested seat in a stable order inside one transaction. If any update fails, it throws and the transaction must roll back all earlier updates. The API returns a conflict rather than a partially successful hold.

The current unit tests verify the service's control flow and absence of an outbox event on failure. A PostgreSQL integration test is required to prove that the first seat update is rolled back when a later seat is unavailable.

## ADR-003: Transactional outbox with at-least-once delivery

**Status:** Accepted

The business state transition and outbox row are persisted in the same local transaction. A relay claims unpublished rows with a time-bounded lease and publishes them to Kafka.

A process can crash after Kafka acknowledges a message but before the database records it as published. Duplicate delivery is therefore possible and expected. Consumers must deduplicate using an immutable event ID and make state transitions idempotent.

## ADR-004: Booking is a durable Saga, not a distributed transaction

**Status:** Accepted

Booking, inventory and payment each own their database. The workflow is coordinated using durable Saga state and explicit compensations.

- Payment failure: release the seat hold and cancel the pending booking.
- Seat confirmation failure after payment success: reconcile the payment and execute a refund/void compensation.
- Ambiguous provider outcome: query/reconcile using the same provider idempotency key before retrying.
- Notification failure: retry independently; do not reverse a completed booking.

No XA/distributed database transaction is used across services.

## ADR-005: Performance claims require reproducible evidence

**Status:** Accepted

Do not state a throughput, p95/p99 latency, availability or concurrency figure as achieved until it is backed by:
1. A versioned test script and commit SHA.
2. Hardware/runtime and dependency topology.
3. Dataset size and traffic shape.
4. Warm-up and measurement duration.
5. Raw k6 output and database/Kafka telemetry.
6. Repeated runs and known limitations.

A test that uses unique seats per virtual user measures independent-seat throughput, not same-seat contention. The load harness distinguishes those scenarios.
