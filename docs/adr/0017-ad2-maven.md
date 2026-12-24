# ADR 0017 — AD2: The backend is built with Maven

- **Status:** Accepted by the decision owner (Person 2), 24 December 2026. To be confirmed at the next weekly sync (consulted: —).
- **Decides:** ARCHITECTURE.md §17 AD2

## Decision

Option **A**: Maven.

## Consequences

- `backend/pom.xml` is the only build file; CI and the Dockerfile use `mvn`.
