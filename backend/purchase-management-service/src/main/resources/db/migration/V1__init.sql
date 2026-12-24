CREATE TABLE purchase_orders (
    id UUID PRIMARY KEY,
    po_number VARCHAR(50) NOT NULL UNIQUE,
    supplier_id UUID NOT NULL,
    destination_id UUID NOT NULL,
    destination_type VARCHAR(20) NOT NULL DEFAULT 'STORE',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    requires_l2_approval BOOLEAN NOT NULL DEFAULT FALSE,
    subtotal NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    tax_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    total_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    expected_date DATE,
    approved_l1_by UUID,
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    rejection_reason VARCHAR(400),
    notes VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE po_items (
    id UUID PRIMARY KEY,
    po_id UUID NOT NULL REFERENCES purchase_orders(id),
    variant_id UUID,
    sku VARCHAR(80) NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    ordered_qty NUMERIC(19,3) NOT NULL,
    received_qty NUMERIC(19,3) NOT NULL DEFAULT 0.000,
    unit_cost NUMERIC(19,4) NOT NULL,
    tax_rate NUMERIC(5,2) NOT NULL DEFAULT 18.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE goods_received_notes (
    id UUID PRIMARY KEY,
    grn_number VARCHAR(50) NOT NULL UNIQUE,
    po_id UUID NOT NULL REFERENCES purchase_orders(id),
    received_total_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    received_by UUID,
    received_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes VARCHAR(400),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE grn_items (
    id UUID PRIMARY KEY,
    grn_id UUID NOT NULL REFERENCES goods_received_notes(id),
    po_item_id UUID NOT NULL REFERENCES po_items(id),
    sku VARCHAR(80) NOT NULL,
    received_qty NUMERIC(19,3) NOT NULL,
    unit_cost NUMERIC(19,4) NOT NULL,
    batch_number VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE purchase_returns (
    id UUID PRIMARY KEY,
    return_number VARCHAR(50) NOT NULL UNIQUE,
    po_id UUID NOT NULL REFERENCES purchase_orders(id),
    supplier_id UUID NOT NULL,
    sku VARCHAR(80) NOT NULL,
    quantity NUMERIC(19,3) NOT NULL,
    return_amount NUMERIC(19,4) NOT NULL,
    reason VARCHAR(400) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(150) NOT NULL,
    topic VARCHAR(150) NOT NULL,
    partition_key VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at TIMESTAMPTZ
);
