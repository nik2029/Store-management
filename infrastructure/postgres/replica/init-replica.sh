#!/bin/bash
set -euo pipefail

PRIMARY_HOST="${POSTGRES_PRIMARY_HOST:-postgres-primary}"
PRIMARY_PORT="${POSTGRES_PRIMARY_PORT:-5432}"
REPLICATOR_USER="${POSTGRES_REPLICATOR_USER:-replicator}"
REPLICATOR_PASS="${POSTGRES_REPLICATOR_PASSWORD:?POSTGRES_REPLICATOR_PASSWORD is required}"

if [ ! -s "${PGDATA}/PG_VERSION" ]; then
    echo "Waiting for PostgreSQL Primary at ${PRIMARY_HOST}:${PRIMARY_PORT}..."
    until pg_isready -h "${PRIMARY_HOST}" -p "${PRIMARY_PORT}" -U "${POSTGRES_USER:-storesphere_admin}"; do
        sleep 2
    done

    echo "Bootstrapping streaming read replica via pg_basebackup..."
    rm -rf "${PGDATA:?}"/*
    export PGPASSWORD="${REPLICATOR_PASS}"
    pg_basebackup \
        -h "${PRIMARY_HOST}" \
        -p "${PRIMARY_PORT}" \
        -U "${REPLICATOR_USER}" \
        -D "${PGDATA}" \
        -Fp -Xs -P -R \
        -S storesphere_replica_slot
    unset PGPASSWORD

    chown -R postgres:postgres "${PGDATA}"
    chmod 0700 "${PGDATA}"
fi

exec docker-entrypoint.sh postgres -c hot_standby=on
