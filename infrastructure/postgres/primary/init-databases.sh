#!/bin/bash
set -euo pipefail

# Initializes the physical replication user/slot and all 18 isolated StoreSphere service databases.
REPLICATOR_USER="${POSTGRES_REPLICATOR_USER:-replicator}"
REPLICATOR_PASS="${POSTGRES_REPLICATOR_PASSWORD:?POSTGRES_REPLICATOR_PASSWORD is required}"
SVC_DEFAULT_PASS="${DB_SVC_DEFAULT_PASSWORD:?DB_SVC_DEFAULT_PASSWORD is required}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    DO \$\$
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '${REPLICATOR_USER}') THEN
            CREATE ROLE ${REPLICATOR_USER} WITH REPLICATION LOGIN PASSWORD '${REPLICATOR_PASS}';
        END IF;
    END
    \$\$;

    SELECT pg_create_physical_replication_slot('storesphere_replica_slot')
    WHERE NOT EXISTS (
        SELECT 1 FROM pg_replication_slots WHERE slot_name = 'storesphere_replica_slot'
    );
EOSQL

SERVICES=(
    "auth"
    "users"
    "stores"
    "catalog"
    "categories"
    "inventory"
    "warehouse"
    "suppliers"
    "purchases"
    "orders"
    "payments"
    "customers"
    "cart"
    "discounts"
    "notifications"
    "invoices"
    "reporting"
    "audit"
)

for svc in "${SERVICES[@]}"; do
    db_name="storesphere_${svc}"
    role_name="svc_${svc}"

    psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
        DO \$\$
        BEGIN
            IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '${role_name}') THEN
                CREATE ROLE ${role_name} WITH LOGIN PASSWORD '${SVC_DEFAULT_PASS}';
            END IF;
        END
        \$\$;

        SELECT 'CREATE DATABASE ${db_name} OWNER ${role_name}'
        WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = '${db_name}')\gexec

        REVOKE ALL ON DATABASE ${db_name} FROM PUBLIC;
        GRANT ALL PRIVILEGES ON DATABASE ${db_name} TO ${role_name};
EOSQL

    psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "${db_name}" <<-EOSQL
        CREATE EXTENSION IF NOT EXISTS pgcrypto;
        ALTER SCHEMA public OWNER TO ${role_name};
EOSQL
done

echo "StoreSphere PostgreSQL primary initialization completed across 18 service databases."
