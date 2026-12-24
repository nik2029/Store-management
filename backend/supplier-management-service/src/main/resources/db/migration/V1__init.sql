CREATE TABLE suppliers (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    legal_name VARCHAR(200) NOT NULL,
    gstin VARCHAR(15) NOT NULL,
    contact_name VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state_code VARCHAR(2) NOT NULL,
    kyc_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    rating_score NUMERIC(4,2) NOT NULL DEFAULT 5.00,
    on_time_pct NUMERIC(5,2) NOT NULL DEFAULT 100.00,
    outstanding_balance NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    total_purchases NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    total_paid NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE supplier_catalog_items (
    id UUID PRIMARY KEY,
    supplier_id UUID NOT NULL REFERENCES suppliers(id),
    variant_id UUID,
    sku VARCHAR(80) NOT NULL,
    supplier_sku VARCHAR(80),
    product_name VARCHAR(200) NOT NULL,
    unit_cost NUMERIC(19,4) NOT NULL,
    lead_time_days INT NOT NULL DEFAULT 7,
    min_order_qty NUMERIC(19,3) NOT NULL DEFAULT 1.000,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_supplier_catalog_sku UNIQUE (supplier_id, sku)
);

CREATE TABLE supplier_ledger_entries (
    id UUID PRIMARY KEY,
    supplier_id UUID NOT NULL REFERENCES suppliers(id),
    entry_type VARCHAR(30) NOT NULL,
    reference_number VARCHAR(80) NOT NULL,
    debit_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    credit_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    balance_after NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    notes VARCHAR(400),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE supplier_payments (
    id UUID PRIMARY KEY,
    supplier_id UUID NOT NULL REFERENCES suppliers(id),
    payment_ref VARCHAR(80) NOT NULL UNIQUE,
    amount NUMERIC(19,4) NOT NULL,
    method VARCHAR(30) NOT NULL,
    paid_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes VARCHAR(400),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE processed_events (
    event_id UUID PRIMARY KEY,
    consumer_group VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
