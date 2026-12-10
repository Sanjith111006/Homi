#!/bin/sh
# Runs once, when the local database volume is first created (DATABASE.md §9.3, ADR 0006).
# homi_owner owns the schema and is used only by Flyway; homi_app is the application;
# homi_readonly is for debugging. Grants on tables are applied by the grants migration.
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
    -v db="$POSTGRES_DB" \
    -v owner_password="$DB_MIGRATION_PASSWORD" \
    -v app_password="$DB_PASSWORD" \
    -v readonly_password="$DB_READONLY_PASSWORD" <<'SQL'
CREATE ROLE homi_owner LOGIN PASSWORD :'owner_password';
CREATE ROLE homi_app LOGIN PASSWORD :'app_password';
CREATE ROLE homi_readonly LOGIN PASSWORD :'readonly_password';

ALTER DATABASE :"db" OWNER TO homi_owner;
ALTER SCHEMA public OWNER TO homi_owner;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
REVOKE ALL ON DATABASE :"db" FROM PUBLIC;
GRANT CONNECT ON DATABASE :"db" TO homi_app, homi_readonly;
SQL
