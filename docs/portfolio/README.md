# Booking Engine: Engineering Portfolio

This folder contains the client-facing engineering case study for the BookMyShow-style distributed booking platform.

## What this project demonstrates

- **Correctness under contention:** PostgreSQL conditional updates are the authority for seat ownership. Multi-seat holds execute in sorted order inside one transaction.
- **Distributed workflow:** Booking and payment state transitions are coordinated through a durable Saga.
- **Reliable event publication:** Domain state and outbox records are committed in the same local transaction. The relay is at-least-once, so consumers must deduplicate immutable event IDs.
- **Operational readiness:** Container, Kubernetes, infrastructure-as-code, metrics, tracing, alerting and runbooks are included.
- **Evidence over claims:** Performance numbers are not published until a repeatable test run, environment description and raw results are attached.

## System context

A customer selects seats for a show. The seat-inventory service attempts an atomic hold. The booking service creates a pending booking and advances a Saga. The payment service creates an idempotent payment attempt and accepts signed provider webhooks. On successful payment, the Saga confirms the held seats and booking. On failure, it releases seats and cancels the pending booking.

See:
- [Architecture decisions](architecture-decisions.md)
- [Reliability and test plan](reliability-test-plan.md)
- [Performance report template](performance-report-template.md)
- [Client demo script](client-demo-script.md)
- [System architecture](../architecture.md)
- [Operational runbooks](../runbooks/)

## Important engineering boundaries

This is a portfolio/reference implementation, not a claim of production deployment or a certified capacity result. The repository includes infrastructure definitions, but those resources are not provisioned by a GitHub checkout. Run load and failure tests in an isolated environment with synthetic data and a non-production payment provider.

## Current validation status

The service-level unit tests are intended to validate deterministic business behaviour. A real PostgreSQL integration test is still required to prove transaction rollback, uniqueness behaviour and concurrent conditional-update semantics end-to-end. Performance thresholds must be calibrated against a documented test environment before being treated as service-level objectives.
