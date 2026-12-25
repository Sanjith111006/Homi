# ADR 0019 — D10 and AD3: Host on Render with a Neon database

- **Status:** Accepted by the decision owner (Person 3), 24 December 2026. Confirmed by the team, 25 December 2026 (consulted: team).
- **Decides:** PRD §14 D10 and ARCHITECTURE.md §17 AD3

## Context

Evaluators need a live link (D10). AD3 asks for container deployment from GitHub with HTTPS, managed PostgreSQL with daily backups, a free tier, and an app that does not sleep, because a sleeping app cannot run scheduled jobs.

## Decision

D10 option **A**, a free-tier cloud host:

- **Application:** one free Render web service built from the root `Dockerfile`, configured in `render.yaml`.
- **Database:** a free Neon PostgreSQL 16 project in the same region, with the separate `homi_owner` and `homi_app` users of ADR 0006.
- One environment (`demo`) serves the evaluation.

## Consequences

- Render's free service sleeps after 15 idle minutes, which does not meet the AD3 criterion by itself. An external HTTP monitor calls `/actuator/health` every 5 minutes to keep it awake (README "Deploying"). If reminders still prove unreliable during evaluation, move the service to a paid plan that does not sleep.
- Neon's free plan keeps 6 hours of history and one manual snapshot, with no scheduled backups, so it does not meet the AD3 backup criterion by itself. A daily `docker/postgres/backup.sh` dump is the backup of record (DATABASE.md §13.2).
- Sources, checked 25 December 2026: <https://neon.com/docs/postgres/backup-restore/history-window>, <https://neon.com/docs/postgres/backup-restore/backups>.
- A push to `main` deploys once its CI checks pass (`autoDeployTrigger: checksPass`), as ARCHITECTURE.md §16.5 requires. Take a Neon branch snapshot before pushing a migration.
- Setup steps are in README "Deploying (free tier)".
