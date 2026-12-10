# Performance tests

Install k6 and use a dedicated non-production environment.

```bash
k6 run -e BASE_URL=https://api-qa.example.com -e INVENTORY_URL=https://api-qa.example.com tests/performance/catalog-and-inventory.js
```

For seat hold/release concurrency, provision a dedicated show with at least `VUS` seats starting at `BASE_SEAT_ID`, obtain a short-lived customer access token and run:

```bash
k6 run -e INVENTORY_URL=https://api-qa.example.com -e SHOW_ID=<show-uuid> -e ACCESS_TOKEN=<short-lived-token> -e BASE_SEAT_ID=10000 -e VUS=30 tests/performance/seat-hold-contention.js
```

Use unique seats per VU, a non-production provider and short-lived credentials. Do not run against production without an approved capacity test window. Increase VUs gradually and monitor DB lock waits, Hikari pending connections, 409 rates, p95/p99 latency and Kafka consumer lag.
