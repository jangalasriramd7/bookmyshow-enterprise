# Deployment and rollback runbook

## Pre-deployment

- CI tests pass; container image is tagged with the immutable Git SHA.
- Review schema migrations for backward compatibility and lock duration.
- Confirm database backup age, Kafka health, available node capacity and HPA/PDB status.
- Confirm the selected overlay has correct RDS, MSK, Redis, OIDC, CORS and ACM values.
- Confirm Secrets Manager `ExternalSecret` resources are Ready.

## Deploy

```bash
kubectl apply -k infra/k8s/overlays/<environment>
kubectl rollout status deployment/seat-inventory -n bms --timeout=5m
kubectl rollout status deployment/booking -n bms --timeout=5m
kubectl rollout status deployment/payment -n bms --timeout=5m
kubectl rollout status deployment/catalog -n bms --timeout=5m
```

Run a smoke test against catalog discovery, seat inventory read, an isolated test-seat hold/release, and a payment sandbox webhook.

## Roll back

```bash
kubectl rollout history deployment/booking -n bms
kubectl rollout undo deployment/booking -n bms
kubectl rollout status deployment/booking -n bms
```

Repeat only for affected services. Prefer a forward fix if a database migration is not backward-compatible. Never roll back a destructive schema migration without a tested restore plan.

## Post-deployment

Watch 5xx, p95 latency, Hikari pending connections, Kafka lag, outbox age and payment/booking state reconciliation for at least 30 minutes.
