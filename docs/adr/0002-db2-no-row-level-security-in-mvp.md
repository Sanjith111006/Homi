# ADR 0002 — DB2: No PostgreSQL Row-Level Security in the MVP

- **Status:** Accepted by the decision owner (Person 3), 10 December 2026. To be confirmed at the next weekly sync (consulted: Person 2).
- **Decides:** DATABASE.md §14 DB2

## Context

RLS needs the household ID set on every pooled connection and a bypass role for scheduler jobs. Mistakes can leak or block data.

## Decision

Option **A**: RLS is not enabled in the MVP. Isolation is enforced by `HouseholdContext`, scoped repository methods, composite foreign keys and cross-household integration tests. The future design is kept in DATABASE.md §9.2.

## Consequences

- Every repository method on household data must take the household ID (DATABASE.md §8.3).
- Revisit before opening HOMI to real users beyond the project.
