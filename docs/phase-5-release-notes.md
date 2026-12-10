# Phase 5 release notes

Phase 5 adds Keycloak-backed authentication, role-aware API protection, JWT-derived customer identity, protected admin workflows, an internal Saga credential, UUID show ID alignment and an Angular movie-to-checkout application.

The local Keycloak realm is imported from `infra/keycloak/realm-bms.json`. The Angular app is in `frontend/`. Detailed startup and operational guidance is in `docs/phase-5-security-frontend.md`.

Validation performed for this drop:
- Maven POM XML parsed successfully.
- All YAML and JSON configuration files parsed successfully.
- All shell scripts passed `bash -n`.
- All TypeScript source files passed TypeScript transpilation syntax checks.
- Full Maven compilation, Spring integration tests and Angular dependency-resolved build were not run in this environment. Maven is unavailable and npm dependency installation did not complete because the package registry was unreachable/time-limited.
