# Incident response runbook

## Severity and first response

- **SEV-1:** booking/seat correctness at risk, payment state ambiguous at scale, or broad customer outage.
- **SEV-2:** one service degraded, elevated errors/latency, or Kafka lag increasing without immediate booking corruption.
- **SEV-3:** isolated non-critical degradation or internal tooling issue.

1. Declare incident, assign incident commander and technical lead, record start time and affected environment.
2. Check Grafana `BookMyShow Service Health`, Alertmanager and AWS CloudWatch dashboards.
3. Check `kubectl get pods,hpa,pdb -n bms`, recent deployments, events and node pressure.
4. Check RDS CPU, connections, free storage, lock waits and Hikari pending connections.
5. Check MSK broker health, under-replicated partitions, consumer lag and outbox age.
6. Check Redis evictions/CPU. Redis is a cache, never the seat ownership source of truth.
7. Preserve logs, traces, event IDs, booking IDs and payment provider references.

## Booking or seat correctness incident

- Stop risky deploys and disable nonessential traffic paths if needed.
- Do not manually mark seats available in Redis or update inventory rows by hand.
- Use the inventory service and database audit trail to inspect hold owner, expiry and booking association.
- Reconcile `PENDING_PAYMENT`, `PAYMENT_SUCCEEDED`, and `CONFIRMED` Saga states with the provider's signed event history.
- For ambiguous payment capture, query the provider and reconcile before releasing seats or retrying capture.
- Any manual data repair requires a reviewed SQL script, a backup/snapshot, dual approval and an audit record.

## Recovery and communication

- Roll back only after confirming schema compatibility and event compatibility.
- Validate health endpoints, catalog read path, seat hold/release, booking Saga and signed payment webhook.
- Communicate customer impact, mitigation and next update time.
- Preserve evidence and complete a blameless post-incident review within two business days.
