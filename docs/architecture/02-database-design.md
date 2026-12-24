# StoreSphere — Database Architecture, Replication & ER Design

## 1. Database Ownership & Isolation Strategy

StoreSphere enforces **Database-per-Service** isolation across **18 stateful microservices** (while `api-gateway` and `config-server` are stateless).

- **Logical & Credential Isolation**: Each service connects using its own PostgreSQL role (`svc_<domain>`) with grants restricted strictly to its own database (`storesphere_<domain>`). Cross-service joins are structurally impossible.
- **Primary + Read Replica Topology**:
  - **PostgreSQL 16 Primary** (`postgres-primary:5432`) handles all write transactions (`INSERT`, `UPDATE`, `DELETE`), Flyway schema migrations, and strict read-your-own-write queries (`SELECT ... FOR UPDATE`).
  - **PostgreSQL 16 Read Replica** (`postgres-replica:5432`) continuously streams Write-Ahead Log (WAL) changes via a physical replication slot (`storesphere_replica_slot`).
  - **Application-Level Read/Write Routing**: `storesphere-common` provides `ReadWriteRoutingDataSource` + `@ReadOnlyConnection` / `@Transactional(readOnly = true)` Spring AOP routing so catalog reads, reporting aggregations, and history endpoints offload seamlessly to the Read Replica.
- **Replication Lag Protection**:
  - Prometheus `postgres-exporter` monitors `pg_stat_replication` lag bytes and replay delay (`pg_last_xact_replay_timestamp()`).
  - Read-after-write flows (e.g., immediate order confirmation fetch after checkout) explicitly bind to Primary (`@PrimaryConnection`) or pass a monotonic consistency token.

```mermaid
flowchart LR
    subgraph Services["Spring Boot Microservice Instance"]
        SVC["Service Layer"]
        AOP["DataSourceRoutingAspect\n(@Transactional(readOnly=true) / @ReadOnlyConnection)"]
        ROUTER["ReadWriteRoutingDataSource\n(AbstractRoutingDataSource)"]
    end

    subgraph PostgresCluster["PostgreSQL 16 HA Cluster"]
        PRI[("PostgreSQL Primary\nWAL Sender + Slot\nAll Writes & Locking Reads")]
        REP[("PostgreSQL Read Replica\nhot_standby = on\nRead-Only & BI Queries")]
        PRI -->|"Async/Sync Physical WAL Stream"| REP
    end

    SVC --> AOP --> ROUTER
    ROUTER -->|"DataSourceType.PRIMARY"| PRI
    ROUTER -->|"DataSourceType.REPLICA"| REP
```

---

## 2. Schema Standards & Conventions

Every table across all 18 databases adheres to these enterprise standards:
1. **Identifiers**: `UUID` primary keys (`gen_random_uuid()` / application UUIDv7 time-ordered generation for B-tree index locality).
2. **Temporal & Audit Columns**:
   - `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`
   - `updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()`
   - `created_by UUID` / `updated_by UUID`
   - `version BIGINT NOT NULL DEFAULT 0` (Optimistic locking for concurrent updates)
3. **Soft Delete Strategy**: Business entities (`stores`, `products`, `categories`, `suppliers`, `customers`, `users`) use `deleted_at TIMESTAMPTZ NULL` + partial unique indexes (`WHERE deleted_at IS NULL`) instead of physical deletes, preserving historical referential integrity for invoices and audit trails. Immutable ledgers (`inventory_movements`, `payment_transactions`, `audit_logs`, `invoices`) are **append-only** and never deleted.
4. **Precision Monetary & Quantity Types**:
   - Currency amounts: `NUMERIC(19, 4)` + `currency CHAR(3) DEFAULT 'INR'` (never `FLOAT`/`DOUBLE`).
   - Stock/measurement quantities: `NUMERIC(19, 3)` to support fractional units (`kg`, `litre`, `meter`) alongside integer piece counts.
5. **Transactional Outbox Table**: Every domain service publishing events includes an `outbox_events` table inside its own database so state changes and event emissions commit atomically in one ACID transaction.

---

## 3. Domain Entity-Relationship Diagrams

### 3.1 Identity, RBAC & Multi-Store Access (`storesphere_auth`, `storesphere_users`, `storesphere_stores`)

```mermaid
erDiagram
    AUTH_USERS ||--o{ REFRESH_TOKENS : "has sessions"
    AUTH_USERS ||--o{ VERIFICATION_TOKENS : "requests OTP/reset"
    AUTH_USERS {
        uuid id PK
        varchar email UK
        varchar phone UK
        varchar password_hash
        boolean email_verified
        boolean mfa_enabled
        int failed_attempts
        timestamptz locked_until
        varchar status
        timestamptz deleted_at
    }
    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        uuid token_family_id
        varchar token_hash UK
        varchar device_info
        inet ip_address
        boolean revoked
        timestamptz expires_at
    }
    VERIFICATION_TOKENS {
        uuid id PK
        uuid user_id FK
        varchar token_type
        varchar code_hash
        timestamptz expires_at
        timestamptz consumed_at
    }

    USER_PROFILES ||--o{ USER_STORE_ROLES : "assigned to"
    ROLES ||--o{ USER_STORE_ROLES : "granted via"
    ROLES ||--o{ ROLE_PERMISSIONS : "contains"
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : "maps"
    USER_PROFILES {
        uuid id PK
        uuid auth_user_id UK
        uuid organization_id
        varchar full_name
        varchar avatar_url
        varchar employee_code
        varchar status
    }
    ROLES {
        uuid id PK
        varchar code UK
        varchar name
        boolean system_role
    }
    PERMISSIONS {
        uuid id PK
        varchar code UK
        varchar module
        varchar description
    }
    USER_STORE_ROLES {
        uuid id PK
        uuid user_id FK
        uuid store_id "Logical ref -> stores"
        uuid role_id FK
        boolean is_default
    }

    STORES ||--o{ STORE_OPERATING_HOURS : "schedules"
    STORES ||--o{ STORE_CONFIGS : "configures"
    STORES {
        uuid id PK
        uuid organization_id
        varchar store_code UK
        varchar name
        varchar gstin
        varchar state_code
        varchar status
        boolean allow_negative_stock
        boolean is_open_now
        timestamptz deleted_at
    }
    STORE_OPERATING_HOURS {
        uuid id PK
        uuid store_id FK
        smallint day_of_week
        time open_time
        time close_time
        boolean is_closed
    }
    STORE_CONFIGS {
        uuid id PK
        uuid store_id FK
        varchar config_key
        jsonb config_value
    }
```

### 3.2 Product Catalog, Categories & Pricing (`storesphere_categories`, `storesphere_catalog`)

```mermaid
erDiagram
    CATEGORIES ||--o{ CATEGORIES : "parent_id"
    CATEGORIES {
        uuid id PK
        uuid parent_id FK
        varchar name
        varchar slug UK
        varchar hsn_default
        int display_order
        boolean active
    }
    BRANDS {
        uuid id PK
        varchar name UK
        varchar slug UK
        varchar logo_url
    }
    PRODUCTS ||--o{ PRODUCT_VARIANTS : "has variants"
    PRODUCTS ||--o{ PRODUCT_IMAGES : "has gallery"
    PRODUCTS {
        uuid id PK
        uuid category_id "Logical ref"
        uuid brand_id "Logical ref"
        varchar name
        varchar slug UK
        varchar hsn_code
        numeric gst_rate
        boolean tax_inclusive
        boolean batch_tracked
        boolean serial_tracked
        boolean expiry_tracked
        varchar status
        timestamptz deleted_at
    }
    PRODUCT_VARIANTS ||--o{ STORE_PRODUCT_PRICES : "store pricing"
    PRODUCT_VARIANTS {
        uuid id PK
        uuid product_id FK
        varchar sku UK
        varchar barcode UK
        varchar qr_payload
        varchar size
        varchar color
        varchar unit_code
        numeric cost_price
        numeric retail_price
        numeric wholesale_price
        numeric mrp
        int low_stock_threshold
    }
    STORE_PRODUCT_PRICES {
        uuid id PK
        uuid variant_id FK
        uuid store_id "Logical ref"
        numeric store_retail_price
        numeric store_wholesale_price
        numeric store_tax_override
        boolean active
    }
    PRODUCT_IMAGES {
        uuid id PK
        uuid product_id FK
        uuid variant_id FK
        varchar s3_key
        varchar url
        boolean is_primary
        int sort_order
    }
```

### 3.3 Inventory, Warehouse, Suppliers & Procurement (`storesphere_inventory`, `storesphere_warehouse`, `storesphere_suppliers`, `storesphere_purchases`)

```mermaid
erDiagram
    WAREHOUSES ||--o{ WAREHOUSE_BINS : "contains"
    WAREHOUSES {
        uuid id PK
        varchar code UK
        varchar name
        varchar state_code
        int capacity_units
        boolean active
    }
    WAREHOUSE_BINS {
        uuid id PK
        uuid warehouse_id FK
        varchar zone
        varchar aisle
        varchar bin_code
    }

    INVENTORY_ITEMS ||--o{ INVENTORY_BATCHES : "tracks batches"
    INVENTORY_ITEMS ||--o{ STOCK_RESERVATIONS : "reserves"
    INVENTORY_ITEMS ||--o{ STOCK_MOVEMENTS : "ledger"
    INVENTORY_ITEMS {
        uuid id PK
        uuid location_id "Store or Warehouse UUID"
        varchar location_type
        uuid variant_id
        varchar sku
        numeric on_hand_qty
        numeric reserved_qty
        numeric available_qty "Generated: on_hand - reserved"
        numeric avg_unit_cost
        int reorder_point
        bigint version
    }
    INVENTORY_BATCHES {
        uuid id PK
        uuid inventory_item_id FK
        varchar batch_number
        varchar serial_number
        date manufactured_date
        date expiry_date
        numeric quantity
        numeric unit_cost
    }
    STOCK_RESERVATIONS {
        uuid id PK
        uuid inventory_item_id FK
        uuid order_id
        varchar idempotency_key UK
        numeric reserved_qty
        varchar status
        timestamptz expires_at
    }
    STOCK_MOVEMENTS {
        uuid id PK
        uuid inventory_item_id FK
        varchar movement_type
        numeric delta_qty
        numeric balance_after
        varchar reference_type
        uuid reference_id
        uuid actor_id
        timestamptz created_at
    }

    SUPPLIERS ||--o{ PURCHASE_ORDERS : "receives PO"
    PURCHASE_ORDERS ||--o{ PO_ITEMS : "lines"
    PURCHASE_ORDERS ||--o{ GOODS_RECEIVED_NOTES : "fulfilled by"
    GOODS_RECEIVED_NOTES ||--o{ GRN_ITEMS : "received qty"
    SUPPLIERS {
        uuid id PK
        varchar code UK
        varchar legal_name
        varchar gstin
        numeric outstanding_balance
        numeric rating_score
    }
    PURCHASE_ORDERS {
        uuid id PK
        varchar po_number UK
        uuid supplier_id FK
        uuid destination_id
        varchar status
        numeric total_amount
        uuid approved_by
    }
    PO_ITEMS {
        uuid id PK
        uuid po_id FK
        uuid variant_id
        numeric ordered_qty
        numeric received_qty
        numeric unit_cost
        numeric tax_rate
    }
    GOODS_RECEIVED_NOTES {
        uuid id PK
        varchar grn_number UK
        uuid po_id FK
        timestamptz received_at
        uuid received_by
    }
```

### 3.4 Orders, POS, Payments, Coupons, Customers & GST Invoices (`storesphere_orders`, `storesphere_payments`, `storesphere_discounts`, `storesphere_customers`, `storesphere_invoices`)

```mermaid
erDiagram
    ORDERS ||--o{ ORDER_ITEMS : "contains"
    ORDERS ||--o{ ORDER_STATUS_HISTORY : "audit trail"
    POS_REGISTERS ||--o{ POS_SHIFTS : "opens/closes"
    ORDERS {
        uuid id PK
        varchar order_number UK
        uuid store_id
        uuid customer_id
        uuid pos_shift_id
        varchar channel "ONLINE | POS"
        varchar status
        varchar idempotency_key UK
        numeric subtotal
        numeric discount_amount
        numeric tax_amount
        numeric grand_total
        bigint version
    }
    ORDER_ITEMS {
        uuid id PK
        uuid order_id FK
        uuid variant_id
        varchar sku
        varchar hsn_code
        numeric quantity
        numeric unit_price
        numeric cgst_amount
        numeric sgst_amount
        numeric igst_amount
        numeric line_total
    }
    POS_SHIFTS {
        uuid id PK
        uuid register_id FK
        uuid cashier_id
        numeric opening_cash
        numeric expected_cash
        numeric counted_cash
        numeric discrepancy
        varchar status
        timestamptz opened_at
        timestamptz closed_at
    }

    PAYMENT_TRANSACTIONS ||--o{ PAYMENT_REFUNDS : "refunded by"
    PAYMENT_TRANSACTIONS {
        uuid id PK
        uuid order_id
        varchar gateway "RAZORPAY | STRIPE | CASH | STORE_CREDIT"
        varchar method "UPI | CARD | CASH | NETBANKING"
        varchar gateway_order_id
        varchar gateway_payment_id UK
        varchar idempotency_key UK
        numeric amount
        varchar currency
        varchar status
    }
    PAYMENT_WEBHOOK_EVENTS {
        uuid id PK
        varchar gateway
        varchar provider_event_id UK
        boolean signature_verified
        jsonb payload
        timestamptz processed_at
    }

    INVOICES ||--o{ CREDIT_DEBIT_NOTES : "adjusted by"
    INVOICES {
        uuid id PK
        varchar invoice_number UK
        uuid order_id UK
        uuid store_id
        varchar store_gstin
        varchar customer_gstin
        varchar supply_type "INTRA_STATE | INTER_STATE"
        numeric taxable_value
        numeric cgst_total
        numeric sgst_total
        numeric igst_total
        numeric grand_total
        varchar pdf_s3_key
    }
    CREDIT_DEBIT_NOTES {
        uuid id PK
        varchar note_number UK
        uuid invoice_id FK
        varchar note_type "CREDIT | DEBIT | REFUND"
        numeric amount
        varchar reason
    }
```

---

## 4. Transactional Outbox & Idempotent Consumer Schema

Every event-producing service owns these two infrastructure tables inside its database:

```sql
CREATE TABLE outbox_events (
    id              UUID PRIMARY KEY,
    aggregate_type  VARCHAR(100) NOT NULL,
    aggregate_id    UUID NOT NULL,
    event_type      VARCHAR(150) NOT NULL,
    topic           VARCHAR(150) NOT NULL,
    partition_key   VARCHAR(100) NOT NULL,
    payload         JSONB NOT NULL,
    headers         JSONB NOT NULL DEFAULT '{}'::jsonb,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, PUBLISHED, FAILED
    retry_count     INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ
);

CREATE INDEX idx_outbox_pending ON outbox_events (status, created_at) WHERE status = 'PENDING';

CREATE TABLE processed_events (
    event_id        UUID PRIMARY KEY,
    consumer_group  VARCHAR(100) NOT NULL,
    processed_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

---

## 5. Flyway Migration Rules

1. Every service stores migrations in `src/main/resources/db/migration/V{N}__{description}.sql`.
2. Migrations **always** run against `PostgreSQL Primary` only (configured via Spring Boot `spring.flyway.url` pointing to Primary datasource even when replica routing is active).
3. Never modify an already-applied migration; always append a forward migration (`V2__...`).
4. Concurrency indexes on large tables in production use `CREATE INDEX CONCURRENTLY` where appropriate (with Flyway non-transactional block metadata).
