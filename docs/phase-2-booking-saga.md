# Phase 2: Booking Service and Saga orchestration

## Implemented in this phase
- Booking aggregate persisted in the Booking service's PostgreSQL database.
- Durable `booking_saga` row tracks the current workflow step.
- Booking creation first obtains a hold from Seat Inventory, then persists a pending booking and Saga record.
- If local persistence fails after the hold succeeds, the service attempts a compensating hold release.
- Payment outcome callback drives the Saga:
  - success: confirm the hold in Seat Inventory, transition booking to CONFIRMED, publish `BookingConfirmed` to the booking outbox
  - failure: release the hold, transition booking to CANCELLED, publish `BookingCancelled`
- Booking outbox schema and migration.
- Dockerfile, Kubernetes Deployment/Service and CI workflow.

## Run locally
Start PostgreSQL and Kafka from the root compose file, then run Seat Inventory and Booking services in separate terminals.

```bash
cd services/booking-service
mvn spring-boot:run
```

Create a pending booking:
```bash
curl -X POST http://localhost:8082/api/v1/bookings \
  -H 'Content-Type: application/json' \
  -d '{
    "customerId":"customer-7",
    "showId":100,
    "seatIds":[1,2],
    "totalAmount":650.00,
    "currency":"INR"
  }'
```

After a payment provider reports success or failure, invoke the internal callback using the returned booking ID:
```bash
curl -X POST http://localhost:8082/api/v1/bookings/BOOKING_UUID/payment-outcome \
  -H 'Content-Type: application/json' \
  -d '{"eventId":"provider-event-123","outcome":"SUCCEEDED","providerReference":"pay-987"}'
```

## Deliberate safety boundary
The HTTP payment-outcome endpoint remains an internal integration seam. Phase 3 now emits payment events through the Payment Outbox and consumes them in Booking Service. The HTTP endpoint is not production-safe until authenticated with service identity. Kafka consumers still need a durable inbox/deduplication table and DLQ/retry policy. The workflow also needs durable reconciliation for ambiguous remote failures.
