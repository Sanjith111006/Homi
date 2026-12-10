# ADR 0001 — DB1: Dietary preference and cuisines live on the household

- **Status:** Accepted by the decision owner (Person 3), 10 December 2026. To be confirmed at the next weekly sync (consulted: Person 2).
- **Decides:** DATABASE.md §14 DB1

## Context

PRD US-07 puts dietary preference and preferred cuisines on the user; FR-HH-07 puts them on the household.

## Decision

Option **A**: store them only on `households` (`dietary_preference`, `preferred_cuisines`). Recipes are cooked for the whole household, so one shared setting applies.

## Consequences

- No per-user override. PRD US-07 wording should be updated by the project lead.
- `users` has no diet or cuisine columns.
