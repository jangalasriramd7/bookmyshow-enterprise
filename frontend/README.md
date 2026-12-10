# BookMyShow Angular application

This folder is a complete Angular standalone application for the Phase 5 customer and admin flows.

## Run locally
- Node.js 20.19+ or 22.12+
- `npm install`
- `npm start`
- Browse to `http://localhost:4200`

The dev proxy routes `/api/catalog`, `/api/inventory`, `/api/bookings`, `/api/payments` and `/api/admin/catalog` to the local Spring services. Keycloak is expected at `http://localhost:8180`.

## Feature structure
- `src/app/core/auth.service.ts`: Keycloak OIDC/PKCE session and role access
- `src/app/core/auth.interceptor.ts`: bearer-token injection
- `src/app/core/auth.guard.ts`: customer/admin route guards
- `src/app/core/bms-api.service.ts`: typed HTTP API boundary
- `src/app/features/movies`: movie discovery, showtime selection, seat map and checkout initiation
- `src/app/features/admin`: movie/show publishing and inventory seeding
- `src/styles.scss`: responsive dark cinema UI

The client never holds or confirms seats itself. The booking Saga calls the inventory service, whose conditional PostgreSQL update is the final authority.
