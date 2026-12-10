# Phase 5: Security and customer application

## What is included

### Identity and access management
- Keycloak realm `bms` provides OIDC Authorization Code + PKCE for the Angular SPA.
- Spring services validate Keycloak JWTs as OAuth2 resource servers. Realm roles are mapped to Spring `ROLE_*` authorities.
- `CUSTOMER` and `ADMIN` realm roles are provisioned in the local realm import.
- Catalog discovery GET endpoints and health endpoints are public; catalog writes and inventory seeding require `ADMIN`.
- Booking and payment APIs require `CUSTOMER` or `ADMIN`. Payment provider webhooks remain public at the HTTP layer and are protected by the existing HMAC signature verifier and replay/inbox handling.
- The booking payment-outcome endpoint and manual refund endpoint are admin-only. Normal booking state transitions are driven by the payment event consumer.
- The API derives customer identity from the verified JWT subject. Client-supplied `customerId` / `userId` fields are not trusted.
- Browser requests use a Keycloak token interceptor; guards protect the customer checkout and admin routes.

### Internal Saga calls
The booking Saga must confirm or release inventory after a Kafka payment event, when there is no browser security context to forward. A separate internal inventory controller uses `X-Internal-Api-Key` and constant-time comparison. Configure the same `INTERNAL_API_KEY` for booking and inventory services. This is a local shared-secret foundation; production should replace it with workload identity / OAuth2 client credentials, network policy and secret-manager rotation.

### Show ID consistency
Catalog show IDs are UUIDs. Phase 5 changes inventory and booking `show_id` storage/API types from BIGINT to VARCHAR so the same catalog UUID is used end-to-end. Flyway V3 migrations preserve old numeric IDs as text.

### Angular customer journey
- Movie discovery and title search
- City/date showtime selection
- Live seat availability from inventory
- Server-side seat hold and booking creation
- Idempotency-Key on payment initiation
- Checkout status display (STUB provider remains pending until a valid signed webhook arrives)
- Admin forms to publish movies/shows and initialise show seat inventory
- Responsive layout, keyboard-operable controls, labels, pressed/disabled states and live status messages

## Local setup

1. Start infrastructure from repository root:
   `docker compose -f infra/docker/docker-compose.yml up -d`
2. Open Keycloak at `http://localhost:8180`, realm `bms`.
   - Demo customer: `customer` / `Customer123!`
   - Demo admin: `admin` / `Admin123!`
   - Keycloak bootstrap admin: `admin` / `admin_dev_password`
3. Start each backend in its own terminal with `mvn spring-boot:run` from its service directory. Set the same `INTERNAL_API_KEY` for booking and inventory if overriding the local default.
4. Create Kafka topics using `bash infra/kafka/create-topics.sh`.
5. Start Angular:
   `cd frontend && npm install && npm start`
   Open `http://localhost:4200`.

## Admin workflow

1. Sign in as `admin`.
2. Publish a movie and wait for the catalog projection to appear in discovery.
3. Copy the movie UUID from the accepted admin response / catalog projection.
4. Publish a show using that movie UUID and an ISO-8601 start/end timestamp.
5. Copy the show UUID and initialise seat inventory for it.
6. Sign in as `customer`, choose the show and available seats, then start checkout.

## Security and production caveats

- Demo passwords and internal API key are intentionally local-only. Never deploy them.
- Configure HTTPS, strict redirect URIs, secure cookies where applicable, CSP, rate limits, bot protection and API gateway/WAF policies before production.
- The current payment gateway is STUB. Do not treat a pending response as captured funds; the signed provider webhook is the payment outcome.
- Amount validation must be enforced server-side against the published show price and any applicable fees/discounts before a production payment is created. The current demo UI sends the catalog price as the amount; do not expose this as a production pricing contract.
- Add ownership-scoped booking history and refund policies before customer self-service refunds.
- Configure CORS for the actual deployment origin; the checked-in local configuration allows `http://localhost:4200` only.
