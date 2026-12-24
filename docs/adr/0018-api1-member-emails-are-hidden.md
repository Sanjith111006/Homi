# ADR 0018 — API1: Members cannot see each other's email addresses

- **Status:** Accepted by the decision owner (Person 2), 24 December 2026. To be confirmed at the next weekly sync (consulted: team).
- **Decides:** API.md §15 API1

## Decision

Option **A**: other members are shown by name and avatar colour only.

## Consequences

- `HouseholdMember` and `UserRef` have no email field. A user sees only their own email, in `Me`.
