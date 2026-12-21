# Client demo script (8-10 minutes)

## 1. Business problem (60 seconds)

"Ticketing systems have a correctness problem during high-demand releases: multiple customers can attempt to buy the same seat at the same time. The system must prevent double booking while keeping the customer flow responsive."

## 2. Architecture (2 minutes)

Walk through:
- Seat inventory owns seat state in PostgreSQL.
- Booking owns booking and Saga state.
- Payment owns attempts, idempotency keys and webhook inbox.
- Kafka carries domain events through transactional outboxes.
- MongoDB/read projections and Redis support discovery/read paths, not seat ownership.

## 3. Correctness walkthrough (2 minutes)

Show the conditional SQL update and explain:
- Why the database update count is the decision.
- Why seat IDs are processed in a stable order.
- Why a failed multi-seat request must roll back as one transaction.
- Why an expired hold cannot be confirmed.

Then show unit tests and explain which guarantees still require PostgreSQL integration tests.

## 4. Distributed workflow (2 minutes)

Walk through the durable Saga:
1. Hold seats.
2. Persist pending booking.
3. Create idempotent payment attempt.
4. Process signed provider webhook.
5. Confirm seats and booking.
6. Compensate on failure.

Explain the ambiguous payment timeout case and why reconciliation is safer than blindly retrying a charge.

## 5. Operations and evidence (2 minutes)

Show:
- Metrics, traces and logs.
- Outbox lag and Kafka consumer lag.
- k6 scenarios and the performance report template.
- Runbooks for incident response, rollback and disaster recovery.

Only show benchmark numbers that have actually been captured and can be reproduced.

## 6. Close (30 seconds)

"This project demonstrates how I approach a business-critical distributed workflow: define invariants, enforce correctness at the transactional boundary, make cross-service progress durable, and validate operational behaviour with measurable evidence."
