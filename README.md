# BookMyShow Enterprise

An implementation-first, AWS-targeted ticketing platform. This repository starts with the critical booking vertical slice: atomic seat holds, booking orchestration boundaries, payment idempotency foundations, and deployment scaffolding.

## Technology baseline
- Java 21, Spring Boot 3.5.x, Spring Security-ready service boundaries
- PostgreSQL as transactional source of truth; MongoDB for catalog/read projections; Redis for cache/ephemeral coordination
- Kafka for domain events; transactional outbox for reliable publication
- Angular standalone architecture, TypeScript, RxJS and Signals
- Docker, Kubernetes/EKS, Helm-ready manifests, AWS S3 + CloudFront
- Micrometer, Prometheus, Grafana, OpenTelemetry-ready observability

## Repository layout
- `services/seat-inventory-service`: implemented atomic seat hold/release/confirm API
- `services/booking-service`: booking aggregate, Saga orchestration and Kafka payment-event consumer
- `services/payment-service`: payment idempotency, provider adapter, webhook inbox, refund foundation and Kafka outbox
- `services/catalog-service`: PostgreSQL catalog commands, transactional outbox, Kafka projections into MongoDB, Redis-cached discovery APIs
- `frontend`: Angular customer journey, Keycloak SPA login and admin catalog portal
- `infra`: local Docker Compose and Kubernetes/AWS deployment foundations
- `docs`: architecture, API contract and implementation roadmap

## Run the first vertical slice locally
Requirements: Docker Compose, Java 21, Maven 3.9+.

1. Start dependencies: `docker compose -f infra/docker/docker-compose.yml up -d`
   The Postgres init script creates `bms_booking`, `bms_payment` and `bms_catalog` databases on first initialization.
2. Start seat inventory service:
   `cd services/seat-inventory-service && mvn spring-boot:run`
3. Seed seats:
   `curl -X POST http://localhost:8081/api/v1/inventory/shows/100/seats -H 'Content-Type: application/json' -d '{"seatIds":[1,2,3,4,5]}'
4. Hold seats:
   `curl -X POST http://localhost:8081/api/v1/seat-holds -H 'Content-Type: application/json' -d '{"showId":100,"seatIds":[1,2],"userId":"user-42","holdSeconds":300}'
5. Check inventory:
   `curl http://localhost:8081/api/v1/inventory/shows/100`

The PostgreSQL conditional update is the correctness boundary. Redis is not the source of truth for seat ownership. A failed multi-seat hold rolls back the whole transaction.

## Important implementation notes
- A hold is temporary, not a confirmed booking.
- Payment capture and booking confirmation must be coordinated by a Saga, with compensating refund/release actions.
- Kafka delivery is at-least-once. Consumers must be idempotent.
- Outbox records are committed in the same database transaction as business state. The relay may publish more than once; event IDs make deduplication possible.
- Do not treat a successful payment-provider response as proof that the booking was committed. Reconcile ambiguous outcomes.

Create local Kafka topics with `bash infra/kafka/create-topics.sh`. Start Catalog with `cd services/catalog-service && mvn spring-boot:run`; it listens on port 8084 and uses PostgreSQL `bms_catalog`, MongoDB and Redis.

Run Booking and Payment in separate terminals using `mvn spring-boot:run` from their service directories. Payment uses the local `STUB` provider and remains PENDING until a signed webhook reports CAPTURED or FAILED.

See `docs/` for architecture, invariants, the Phase 2 Saga workflow, Phase 3 payment implementation notes and Phase 4 CQRS guide (`docs/phase-4-cqrs.md`).
\n## Phase 5: secure customer app\n\nStart Keycloak with the Docker Compose stack, then run the four Spring services and the Angular app. The local realm is imported from `infra/keycloak/realm-bms.json`; use the demo accounts documented in `docs/phase-5-security-frontend.md`. Angular runs from `frontend` with `npm install && npm start`.\n
## Phase 6: AWS production-operations foundation

Terraform infrastructure lives in `infra/terraform` and provisions VPC, private EKS, encrypted RDS PostgreSQL, MSK with SASL/IAM, TLS ElastiCache Redis, ECR, S3/CloudFront and AWS WAF. Kubernetes environment overlays are in `infra/k8s/overlays/{dev,qa,staging,prod}`; the alternative Helm chart is in `infra/helm/bms-services`.

Platform add-on installation, database/secret bootstrap and Kafka topic provisioning scripts are under `infra/aws`. Prometheus/Grafana, OpenTelemetry-to-X-Ray configuration and alert rules are under `infra/observability`. Load/chaos test harnesses and operational runbooks are under `tests/` and `docs/runbooks/`.

Start with `docs/phase-6-production-operations.md` and `infra/terraform/README.md`. AWS resources are not created by this repository automatically. Review Terraform plans and expected AWS charges before applying. The EKS API is private by default and the production deployment workflow expects a self-hosted runner inside the VPC.


## Engineering portfolio case study

See [`docs/portfolio/`](docs/portfolio/README.md) for the client-facing booking-engine case study, architecture decisions, reliability test plan, reproducible performance-report template and demo walkthrough. Performance claims are intentionally marked as unmeasured until supported by captured test evidence.
