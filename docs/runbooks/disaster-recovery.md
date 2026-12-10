# Backup and disaster recovery

## Target objectives (initial proposal, validate with the business)

| Component | Initial RPO | Initial RTO | Recovery method |
|---|---:|---:|---|
| RDS PostgreSQL | 5 minutes (PITR) | 1-2 hours | Restore to point in time, validate, promote endpoint |
| MongoDB catalog projections | 15 minutes, subject to Atlas policy | 2 hours | Restore snapshot, replay catalog Kafka events |
| MSK Kafka | Topic retention dependent | 1-4 hours | Restore cluster/config, replay from retained source/outbox |
| Redis | Cache loss acceptable | 30 minutes | Recreate cache from source-of-truth projections |
| Angular assets | Near zero with S3 versioning | 30 minutes | Restore S3 object versions and invalidate CloudFront |

These are design targets, not tested guarantees. Run quarterly restore exercises and record actual RPO/RTO.

## RDS recovery

1. Confirm incident scope and obtain incident commander approval.
2. Identify the last known-good point-in-time from automated backup retention.
3. Restore to a new DB instance, never overwrite the failed instance in place.
4. Validate schemas, Flyway history, row counts, critical booking/seat invariants and event outbox consistency.
5. Update application secret/config endpoint only after validation.
6. Roll services gradually and run booking/payment reconciliation before reopening traffic.

## Event recovery

- Preserve Kafka topic names, partition counts, retention and consumer group offsets as infrastructure-as-code.
- Prefer replay from transactional outbox and idempotent consumers.
- Do not reset offsets or replay payment events without provider reconciliation and a duplicate-processing plan.
- Confirm all consumer inbox/deduplication tables are retained with the database backups.

## Regional recovery gaps

The current Terraform stack is single-region. Production DR requires a separately provisioned recovery region, copied RDS snapshots, S3 replication, MongoDB cross-region backups, MSK replication strategy (e.g. MirrorMaker 2 or managed replication), DNS failover, and a tested secret/config replication procedure. Do not claim multi-region HA until that exercise has passed.
