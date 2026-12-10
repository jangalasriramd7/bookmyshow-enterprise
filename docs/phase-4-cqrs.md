# Phase 4: CQRS, Kafka projections, MongoDB and Redis

## Architectural boundary
- PostgreSQL is the write-side source of truth for catalog commands in `catalog-service`.
- `catalog_outbox` is committed in the same transaction as each movie/show command.
- The outbox relay publishes `MoviePublished` and `ShowPublished` to Kafka topic `catalog.events`.
- The projection consumer writes deterministic document IDs into MongoDB `movie_read` and `show_read`.
- MongoDB is the read model for movie discovery, title search and show discovery.
- Redis caches read endpoints with bounded TTLs. Projection events invalidate affected cache families.
- Booking, payment and seat ownership remain transactional PostgreSQL responsibilities. Redis/MongoDB never decide seat ownership.

## Implemented APIs

Create/publish movie (admin endpoint; secure it with JWT/RBAC in Phase 5):
```bash
curl -X POST http://localhost:8084/api/v1/admin/catalog/movies \
  -H 'Content-Type: application/json' \
  -d '{
    "title":"Interstellar",
    "synopsis":"A team travels beyond the solar system.",
    "language":"English",
    "durationMinutes":169,
    "genres":["Sci-Fi","Drama"],
    "certificate":"UA",
    "posterUrl":"https://cdn.example.com/posters/interstellar.jpg",
    "releaseDate":"2026-12-01"
  }'
```

Create show:
```bash
curl -X POST http://localhost:8084/api/v1/admin/catalog/shows \
  -H 'Content-Type: application/json' \
  -d '{
    "movieId":"MOVIE_UUID_FROM_RESPONSE",
    "theatreId":"blr-pvr-001",
    "theatreName":"PVR Orion",
    "city":"Bengaluru",
    "screenName":"Audi 1",
    "startsAt":"2026-12-03T13:00:00Z",
    "endsAt":"2026-12-03T15:49:00Z",
    "format":"IMAX",
    "language":"English",
    "basePrice":350.00
  }'
```

Read APIs:
```bash
curl 'http://localhost:8084/api/v1/catalog/movies'
curl 'http://localhost:8084/api/v1/catalog/movies?q=interstellar'
curl 'http://localhost:8084/api/v1/catalog/movies/MOVIE_UUID'
curl 'http://localhost:8084/api/v1/catalog/movies/MOVIE_UUID/shows?city=Bengaluru&date=2026-12-03'
curl 'http://localhost:8084/api/v1/catalog/shows?city=Bengaluru&date=2026-12-03'
```

Command endpoints return `202 Accepted`: the write transaction is complete, but Mongo projections update asynchronously. Read-after-write is therefore eventually consistent.

## Local run
1. Start dependencies with Docker Compose.
2. Ensure PostgreSQL database `bms_catalog` exists. On a fresh volume, the init script creates it. On an existing volume, run `CREATE DATABASE bms_catalog OWNER bms;` once as the postgres superuser.
3. Create Kafka topics: `bash infra/kafka/create-topics.sh`.
4. Start catalog service: `cd services/catalog-service && mvn spring-boot:run`.
5. Publish a movie, then query it after the projection consumer has processed the Kafka event.

## Reliability details
- Catalog command state and outbox event commit atomically in PostgreSQL.
- Outbox claims use `FOR UPDATE SKIP LOCKED` and expiring leases, so multiple relay replicas can work concurrently.
- Relay can publish duplicates if it crashes after Kafka acknowledgement but before marking the row published. Projection writes use stable Mongo `_id` values and an event inbox.
- Projection consumer retries five deliveries with exponential backoff and routes exhausted events to a `.DLT` topic.
- Redis cache TTLs: movie detail 5 minutes, movie list 45 seconds, search 30 seconds, show discovery 20 seconds.
- Cache invalidation follows projection updates. TTL remains a safety net.
- Show discovery returns at most 200 entries per query. Add pagination and query budgets before large-city production traffic.

## Operational caveats
- Admin catalog endpoints are not authenticated yet. Do not expose them publicly until Phase 5 JWT/RBAC is added.
- Local Kafka uses one broker and replication factor 1. Production topics should use replication factor 3, appropriate min ISR, retention, ACLs and quotas.
- The projection inbox is written after idempotent Mongo upsert. A crash before inbox insertion causes a harmless re-upsert.
- The DLT is durable, but automated alerting and replay tooling belong in Phase 6.
- Redis is a performance cache only. A Redis outage must degrade to Mongo reads, not change business correctness.
