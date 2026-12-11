#!/bin/sh
# Logical backup of the HOMI database (DATABASE.md §13.2): a custom-format pg_dump,
# checked by listing its contents. pg_dump runs in the postgres:16-alpine image so its
# version always matches the server; only Docker is needed.
#
# Connection settings are the standard libpq variables, read from the environment:
#   PGHOST PGPORT PGDATABASE PGUSER PGPASSWORD PGSSLMODE
# Use the migration (schema owner) user: the read-only user cannot see the secret
# tables, so its dump would be incomplete. For the local Compose database use
# PGHOST=host.docker.internal, because pg_dump runs inside a container.
#
# Usage: docker/postgres/backup.sh [output-directory]   (default: ./backups)
# Dumps contain personal data: keep them out of the repository (.gitignore) and
# store them only in private, access-controlled storage (DATABASE.md §10.2).
set -eu

: "${PGHOST:?Set PGHOST}"
: "${PGDATABASE:?Set PGDATABASE}"
: "${PGUSER:?Set PGUSER (the migration user)}"
: "${PGPASSWORD:?Set PGPASSWORD}"

out_dir=${1:-./backups}
mkdir -p "$out_dir"
# pwd -W gives a Windows path under Git Bash, which docker.exe needs for -v.
out_dir=$(cd "$out_dir" && { pwd -W 2>/dev/null || pwd; })
file="homi-$(date -u +%Y%m%dT%H%M%SZ).dump"

pg() {
    MSYS_NO_PATHCONV=1 docker run --rm \
        -e PGHOST -e PGPORT -e PGDATABASE -e PGUSER -e PGPASSWORD -e PGSSLMODE \
        -v "$out_dir:/backup" \
        postgres:16-alpine "$@"
}

# --no-owner/--no-privileges: a restore must work on hosts whose role names differ.
pg pg_dump --format=custom --compress=6 --no-owner --no-privileges --file="/backup/$file"

# A dump that cannot be listed is not a backup.
tables=$(pg pg_restore --list "/backup/$file" | grep -c " TABLE public " || true)
if [ "$tables" -eq 0 ]; then
    echo "Backup check failed: $file contains no tables" >&2
    exit 1
fi

echo "Backup written: $out_dir/$file ($tables tables)"
