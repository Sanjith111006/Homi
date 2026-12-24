# ADR 0016 — D9: Personal tasks are visible only to their owner

- **Status:** Accepted by the decision owner (Person 2), 24 December 2026. To be confirmed at the next weekly sync (consulted: team).
- **Decides:** PRD §14 D9

## Decision

Option **A**: tasks are private to the user who owns them, also from the household Owner. Shared work belongs in HomeCare chores.

## Consequences

- Every task query is scoped by household and user; other members get `404`.
- The cross-household sweep and the task tests guard this.
