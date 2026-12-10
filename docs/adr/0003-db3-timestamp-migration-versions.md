# ADR 0003 — DB3: Global timestamp migration versions

- **Status:** Accepted by the decision owner (Person 3), 10 December 2026. To be confirmed at the next weekly sync (consulted: team). Supersedes ARCHITECTURE.md AD6.
- **Decides:** DATABASE.md §14 DB3

## Context

Per-module number blocks (AD6) break Flyway's ordering: once `V201` is applied, a new `V102` is rejected unless `outOfOrder` is enabled, which makes schema history depend on deployment timing.

## Decision

Option **A**: one global sequence of timestamp versions, `V<yyyy>_<MM>_<dd>_<HHmm>__<module>_<description>.sql`, for example `V2026_12_15_1030__pantry_add_storage_location.sql`.

- Before merging, the author rebases on `main`. If `main` has a newer migration, they rename theirs with a new timestamp.
- CI fails if a pull request adds a migration whose version is not higher than the latest one on `main`.
- `outOfOrder` stays off.

## Consequences

- Versions sort correctly as text and as Flyway versions.
- ARCHITECTURE.md §8.5 and AD6 are superseded by this ADR.
