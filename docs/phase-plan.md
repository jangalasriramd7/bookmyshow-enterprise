# Delivery plan

## Phase 1 (this drop): concurrency-safe booking foundation
- [x] Repository structure and architecture/invariants
- [x] Seat inventory API with atomic PostgreSQL conditional updates
- [x] All-or-nothing multi-seat holds through one database transaction
- [x] Hold expiry and ownership-checked confirm/release
- [x] Outbox table and Kafka publisher starter
- [x] Booking and payment database ownership/schema starters
- [x] Angular seat-selection feature starter
- [x] Docker Compose dependencies, Kubernetes deployment/HPA, CI build

## Phase 2: complete booking Saga
- Implement booking aggregate and state machine
- Implement service-to-service authentication and seat hold client
- Persist Saga state and step attempts
- Add timeout scheduler, retries, compensation and reconciliation
- Add idempotent Kafka consumers with inbox/deduplication tables

## Phase 3: payment
- Payment provider adapter interface and sandbox integration
- Idempotency key + canonical request hash validation
- Provider idempotency key propagation
- Webhook signature validation and replay protection
- Authorization/capture/refund state machine
- Reconciliation for ambiguous provider timeouts

## Phase 4: catalog, discovery and CQRS (foundation implemented)
- [x] Catalog command-side PostgreSQL write model and Flyway schema
- [x] Transactional catalog Outbox and Kafka relay
- [x] MongoDB movie/show read projections
- [x] Kafka projection consumer with event inbox and retry/DLT topics
- [x] Redis cache with bounded TTLs and event-driven invalidation
- [x] Movie search, movie detail, city and show discovery APIs
- [ ] Add pagination, relevance ranking and production search engine (OpenSearch)
- [ ] Add booking-history projections and cross-service read APIs
- [ ] Add automated DLT alerting/replay operations

## Phase 5: security and frontend (foundation implemented)
- [x] Keycloak OIDC/JWT resource-server validation and realm-role RBAC
- [x] Customer/admin identity derived from verified JWT claims
- [x] Internal Saga inventory confirmation/release credential
- [x] UUID show IDs shared by catalog, booking and inventory
- [x] Angular movie discovery, showtimes, seat map and checkout initiation
- [x] Admin movie/show publishing and inventory seeding UI
- [x] Responsive and accessible form/control foundations
- [ ] Production workload identity, secret rotation, server-side price verification and ownership-scoped booking history
- [ ] Real payment provider checkout, refund workflow and end-to-end browser tests

## Phase 6: production operations (deployment foundation implemented)
- [x] Terraform AWS foundation: VPC, private EKS, RDS, MSK SASL/IAM, ElastiCache, S3, CloudFront and WAF
- [x] ECR repositories, GitHub OIDC deploy role, EKS Pod Identity and External Secrets IAM
- [x] Helm chart plus DEV/QA/STAGING/PROD Kustomize overlays
- [x] CI/CD workflow for immutable image builds, EKS rollout and Angular S3/CloudFront release
- [x] Prometheus/Grafana dashboard, ServiceMonitor, Alertmanager rules and ADOT-to-X-Ray tracing
- [x] Incident, rollback, capacity and disaster-recovery runbooks
- [x] k6 load scripts and controlled pod-disruption test harness
- [ ] Execute Terraform plan/apply and application deployment in a non-production AWS account
- [ ] Execute load/soak/chaos/security and database restore exercises; record measured RPO/RTO
- [ ] Provision and test cross-region DR, MongoDB managed backup and alert notification integrations
