# Performance report template

> Status: NOT YET MEASURED. Replace every placeholder with captured results before publishing a performance claim.

## Test metadata

| Field | Value |
|---|---|
| Commit SHA | `<commit>` |
| Date / timezone | `<date>` |
| Environment | `<cloud/instance/region>` |
| Service replicas | `<count and resources>` |
| PostgreSQL | `<version, instance, storage>` |
| Kafka | `<version, broker count, partitions>` |
| Dataset | `<shows, seats per show, total rows>` |
| k6 version | `<version>` |
| Scenario | `<independent-seat / same-seat contention / mixed>` |
| VUs / duration | `<values>` |

## Results

| Metric | Result | Acceptance target | Notes |
|---|---:|---:|---|
| Requests/sec | TBD | TBD | Include successful and conflict requests separately |
| p50 latency | TBD | TBD | |
| p95 latency | TBD | TBD | |
| p99 latency | TBD | TBD | |
| HTTP unexpected-error rate | TBD | TBD | Exclude documented 409 conflicts from unexpected failures |
| Successful hold rate | TBD | TBD | |
| Conflict rate | TBD | TBD | Expected to be high in same-seat contention |
| DB lock wait | TBD | TBD | |
| Hikari pending connections | TBD | TBD | |
| Kafka outbox oldest age | TBD | TBD | |

## Run procedure

1. Provision a dedicated test environment and synthetic show/seat data.
2. Record the commit SHA, infrastructure sizing and dependency versions.
3. Run a short warm-up, then a measured run.
4. Capture k6 JSON/summary output and Prometheus/Grafana telemetry.
5. Repeat at least three times and report variance.
6. Run the same-seat contention test separately from independent-seat throughput.
7. Tear down test data and infrastructure after review.

## Interpretation

Document the first bottleneck observed, evidence supporting it, the change made, and a before/after comparison under the same environment and workload. Do not extrapolate a single short test into production capacity.
