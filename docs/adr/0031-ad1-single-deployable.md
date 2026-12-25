# ADR 0031 — AD1: One deployable, with Spring Boot serving the React build

- **Status:** Accepted by the decision owner (Person 3), 25 December 2026. To be confirmed at the next weekly sync (consulted: Persons 1 and 2).
- **Decides:** ARCHITECTURE.md §17 AD1

## Decision

Option **A**: Spring Boot serves the React build, so HOMI is one container with one URL.

## Consequences

- The root `Dockerfile` already builds it this way, and `render.yaml` deploys one web service (ADR 0019).
- The UI and API share an origin, so CORS stays disabled and the refresh cookie needs no cross-site settings.
- A frontend change redeploys the backend too.
