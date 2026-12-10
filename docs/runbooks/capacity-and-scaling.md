# Capacity and scaling

## Signals

- API request rate, p50/p95/p99 latency, 4xx/5xx ratio.
- Seat hold conflict rate and transaction duration.
- Hikari active/idle/pending connections, DB CPU, IOPS, lock waits and free storage.
- Kafka consumer lag, outbox oldest unpublished age, partition skew and broker disk.
- Redis CPU, evictions, memory and cache hit ratio.
- EKS node CPU/memory, pod restarts, pending pods and HPA desired/current replicas.

## Scaling order

1. Verify downstream capacity before increasing application replicas.
2. Scale stateless API deployments using HPA and load test.
3. Ensure RDS max connections and Hikari pool totals remain below the database connection budget.
4. Add Kafka partitions only with an explicit key/order and consumer-group plan.
5. Scale MSK brokers/storage after checking partition distribution and replication.
6. Redis is cache-only. Evictions should not affect seat ownership correctness.
7. Use Karpenter or managed node group scaling only after checking pod requests and disruption budgets.

## Seat inventory guardrails

- PostgreSQL conditional updates and transaction boundaries remain the seat ownership authority.
- Do not replace atomic DB holds with cache locks.
- Load test hot-show contention, expiry, release, duplicate requests and multi-seat rollback.
- Alert on DB lock waits and p95 hold latency before raising concurrency limits.
