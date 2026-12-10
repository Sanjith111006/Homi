# ADR 0006 — DB7: Separate migration and application database users

- **Status:** Accepted by the decision owner (Person 3), 10 December 2026. To be confirmed at the next weekly sync (consulted: Person 2).
- **Decides:** DATABASE.md §14 DB7

## Decision

Option **A** where the host allows it:

| Role | Used by | Privileges |
|---|---|---|
| `homi_owner` | Flyway only (`DB_MIGRATION_USERNAME` / `DB_MIGRATION_PASSWORD`) | Owns the schema |
| `homi_app` | The running application (`DB_USERNAME` / `DB_PASSWORD`) | `SELECT`, `INSERT`, `UPDATE`, `DELETE` |
| `homi_readonly` | Team debugging | `SELECT`, without secret columns and tables |

Roles are created outside migrations (by `docker/postgres/init` locally, by the host's console in `demo`/`prod`). The grants migration only grants to roles that exist, so it also works on hosts with a single user (option B fallback).

## Consequences

- `DB_MIGRATION_USERNAME` and `DB_MIGRATION_PASSWORD` are already in API.md §13.1. ARCHITECTURE.md §13.3 still needs them added (Person 2 owns that document).
- When they are unset, Flyway falls back to `DB_USERNAME` / `DB_PASSWORD` (single-user hosts and local quick starts).
- If the chosen host's free tier offers only one user, that user is used for both and the limitation is recorded here.
