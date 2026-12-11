#!/bin/sh
# Restores a backup made by backup.sh into an EMPTY database (DATABASE.md §13.3–13.4).
# Use it for the restore drill and for copying one household's rows back after a bug:
# never restore over a database that is in use. The script refuses a target that
# already has tables, so it cannot overwrite live data.
#
# Connection settings for the TARGET database are the standard libpq variables:
#   PGHOST PGPORT PGDATABASE PGUSER PGPASSWORD PGSSLMODE
# PGUSER becomes the owner of the restored objects. The dump keeps Flyway's history
# table, so the application starts on the restored database without re-running
# migrations. For the local Compose database use PGHOST=host.docker.internal.
#
# Usage: docker/postgres/restore.sh path/to/homi-<timestamp>.dump
set -eu

: "${1:?Usage: restore.sh path/to/backup.dump}"
: "${PGHOST:?Set PGHOST}"
: "${PGDATABASE:?Set PGDATABASE (an empty database)}"
: "${PGUSER:?Set PGUSER}"
: "${PGPASSWORD:?Set PGPASSWORD}"

[ -f "$1" ] || { echo "No such file: $1" >&2; exit 1; }
# pwd -W gives a Windows path under Git Bash, which docker.exe needs for -v.
dump_dir=$(cd "$(dirname "$1")" && { pwd -W 2>/dev/null || pwd; })
dump_file=$(basename "$1")

pg() {
    MSYS_NO_PATHCONV=1 docker run --rm \
        -e PGHOST -e PGPORT -e PGDATABASE -e PGUSER -e PGPASSWORD -e PGSSLMODE \
        -v "$dump_dir:/backup:ro" \
        postgres:16-alpine "$@"
}

existing=$(pg psql -X -At -v ON_ERROR_STOP=1 \
    -c "SELECT count(*) FROM pg_tables WHERE schemaname = 'public'")
if [ "$existing" != "0" ]; then
    echo "Refusing to restore: $PGDATABASE already has $existing tables. Use a new, empty database." >&2
    exit 1
fi

started=$(date +%s)
pg pg_restore --no-owner --no-privileges --exit-on-error --single-transaction \
    --dbname="$PGDATABASE" "/backup/$dump_file"

migrations=$(pg psql -X -At -v ON_ERROR_STOP=1 \
    -c "SELECT count(*) FROM flyway_schema_history WHERE success")
households=$(pg psql -X -At -v ON_ERROR_STOP=1 -c "SELECT count(*) FROM households")

echo "Restored $dump_file into $PGDATABASE in $(( $(date +%s) - started ))s:" \
    "$migrations applied migrations, $households households."
