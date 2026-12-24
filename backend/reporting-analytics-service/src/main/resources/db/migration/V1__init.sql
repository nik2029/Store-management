CREATE TABLE sales_daily_projections (
    id UUID PRIMARY KEY,
    report_date DATE NOT NULL,
    store_id UUID NOT NULL,
    store_name VARCHAR(180) NOT NULL DEFAULT 'StoreSphere Store',
    orders_count INT NOT NULL DEFAULT 0,
    gross_sales NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    discount_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    cgst_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    sgst_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    igst_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    tax_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    cogs_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    net_revenue NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_sales_date_store UNIQUE (report_date, store_id)
);

CREATE TABLE product_sales_projections (
    id UUID PRIMARY KEY,
    sku VARCHAR(80) NOT NULL UNIQUE,
    product_name VARCHAR(200) NOT NULL,
    units_sold NUMERIC(19,3) NOT NULL DEFAULT 0.000,
    total_revenue NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE inventory_snapshots (
    id UUID PRIMARY KEY,
    location_id UUID NOT NULL,
    sku VARCHAR(80) NOT NULL,
    available_qty NUMERIC(19,3) NOT NULL DEFAULT 0.000,
    valuation_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    low_stock BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_inv_snap_loc_sku UNIQUE (location_id, sku)
);

CREATE TABLE purchase_summary_projections (
    id UUID PRIMARY KEY,
    supplier_id UUID NOT NULL UNIQUE,
    po_count INT NOT NULL DEFAULT 0,
    total_spend NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE payment_summary_projections (
    id UUID PRIMARY KEY,
    gateway VARCHAR(30) NOT NULL,
    method VARCHAR(30) NOT NULL,
    tx_count INT NOT NULL DEFAULT 0,
    captured_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    refunded_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_pay_gw_method UNIQUE (gateway, method)
);

CREATE TABLE processed_events (
    event_id UUID PRIMARY KEY,
    consumer_group VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
