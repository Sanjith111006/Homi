# ADR 0005 — DB6: Retention for meal plans, device log and outfit wears

- **Status:** Accepted by the decision owner (Person 3), 10 December 2026. Confirmed by the team, 25 December 2026 (consulted: Person 4).
- **Decides:** DATABASE.md §14 DB6

## Decision

Accept the values in DATABASE.md §12:

| Data | Retention |
|---|---|
| `meal_plans` with status `COOKED` or `CANCELLED` | 90 days |
| `device_state_log` | 30 days |
| `outfit_wears` | 90 days |

## Consequences

The daily cleanup job applies these alongside the PRD DR-06 periods.
