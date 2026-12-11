# Homi

Smart personal household assistant: a Spring Boot modular monolith, a React PWA and one PostgreSQL database. Product, design, architecture, data and API documents are in [`docs/`](docs/); ownership is in [`docs/TEAM.md`](docs/TEAM.md) and agent rules in [`docs/AGENTS.md`](docs/AGENTS.md). Approved decisions are in [`docs/adr/`](docs/adr/).

## Prerequisites

| Tool | Version |
|---|---|
| Java (JDK) | 21 or newer (the build targets 21) |
| Maven | 3.9 or newer |
| Node.js | 24 |
| Docker | Docker Desktop or Docker Engine with Compose v2 (needed for the local database and the integration tests) |

## First-time setup

1. Copy the environment template and replace every value:

   ```sh
   cp .env.example .env
   ```

   `.env` is git-ignored. Never commit real values.

2. Start PostgreSQL 16:

   ```sh
   docker compose up -d db
   ```

   On first start, [`docker/postgres/init`](docker/postgres/init/01-create-roles.sh) creates three roles: `homi_owner` for Flyway, `homi_app` for the application and `homi_readonly` for debugging (DATABASE.md §9.3). If you change role passwords in `.env` later, recreate the volume with `docker compose down -v`. This deletes all local data.

## Running the backend

Export the variables from `.env` into your shell or IDE run configuration, then:

```sh
cd backend
mvn spring-boot:run
```

At start-up Flyway connects as `DB_MIGRATION_USERNAME` and applies:

- versioned migrations in `backend/src/main/resources/db/migration/`, the whole schema in DATABASE.md;
- repeatable seeds in `backend/src/main/resources/db/seed/`: the ingredient catalogue (200+) and the system recipe library (60+).

With `SPRING_PROFILES_ACTIVE=dev` (or `demo`) Flyway also loads the demo household from `backend/src/main/resources/db/demo/`: three fictional members with pantry, meals, shopping, tasks, chores, wardrobe and devices covering journeys J1–J8. Its dates are relative to the day it was loaded. It is never loaded in `prod`.

The application itself connects as `DB_USERNAME` (`homi_app`).

## Running the frontend

```sh
cd frontend
npm ci
npm run dev        # mock API (MSW), no backend needed
npm run dev:api    # proxies /api to the backend on port 8080
```

## Full stack in Docker

```sh
docker compose --profile full up --build
```

This builds the image from the multi-stage [`Dockerfile`](Dockerfile) (React build → Spring Boot jar → JRE 21, non-root) and runs it on <http://localhost:8080>.

## Tests and checks

| Area | Command |
|---|---|
| Backend: unit and integration tests | `cd backend && mvn verify` (Docker must be running: Testcontainers starts PostgreSQL 16) |
| Frontend | `cd frontend && npm run typecheck && npm run lint && npm test && npm run build` |
| Docker image | `docker build -t homi:local .` |

CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs all of these on every push to `main`. It also checks the migration rules below against `main` as it was before the push.

## Database migrations

- File name: `V<yyyy>_<MM>_<dd>_<HHmm>__<module>_<description>.sql`, for example `V2026_12_15_1030__pantry_add_storage_location.sql` ([ADR 0003](docs/adr/0003-db3-timestamp-migration-versions.md)).
- Before pushing, pull `main`. If it has a newer migration, rename yours with a newer timestamp. CI rejects a migration that does not sort after the latest one already on `main`.
- Never edit, rename or delete a migration that is on `main`. Fix forward with a new one (CI enforces this).
- Seeds are insert-or-update by seed key and never delete rows (DATABASE.md §11.4).
- Every migration or seed change needs Person 3's review (TEAM.md §6.2).

## Database backups

Both scripts need only Docker. Connection settings come from the standard `PG*` variables. Run the commands from Git Bash or another POSIX shell. The examples use the local Compose database (`PGHOST=host.docker.internal`); for the demo or production database, use its host and `PGSSLMODE=require`.

```sh
# Back up (as the schema owner) to ./backups/homi-<timestamp>.dump
PGHOST=host.docker.internal PGDATABASE=homi PGUSER=homi_owner PGPASSWORD=... docker/postgres/backup.sh

# Restore into a NEW, empty database (the script refuses one that already has tables)
PGHOST=host.docker.internal PGDATABASE=homi_drill PGUSER=homi_owner PGPASSWORD=... docker/postgres/restore.sh backups/homi-<timestamp>.dump
```

Dumps contain personal data. Never commit them (`*.dump` is git-ignored) and never restore production or demo dumps onto a laptop. The schedule, the recovery procedures and the restore drill are in DATABASE.md §13.
