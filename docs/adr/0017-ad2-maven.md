# ADR 0017 — AD2: The backend is built with Maven

- **Status:** Accepted by the decision owner (Person 2), 24 December 2026. Confirmed by the team, 25 December 2026 (consulted: —).
- **Decides:** ARCHITECTURE.md §17 AD2

## Decision

Option **A**: Maven.

## Consequences

- `backend/pom.xml` is the only build file; CI and the Dockerfile use `mvn`.
