CREATE TABLE inventory_items (
    id UUID PRIMARY KEY,
    location_id UUID NOT NULL,
    location_type VARCHAR(20) NOT NULL DEFAULT 'STORE',
    variant_id UUID,
    sku VARCHAR(80) NOT NULL,
    product_name VARCHAR(200) NOT NULL DEFAULT '',
    on_hand_qty NUMERIC(19,3) NOT NULL DEFAULT 0.000,
    reserved_qty NUMERIC(19,3) NOT NULL DEFAULT 0.000,
    avg_unit_cost NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    reorder_point INT NOT NULL DEFAULT 10,
    allow_negative_stock BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_inventory_location_sku UNIQUE (location_id, sku)
);

CREATE TABLE inventory_batches (
    id UUID PRIMARY KEY,
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    batch_number VARCHAR(80) NOT NULL,
    serial_number VARCHAR(120),
    manufactured_date DATE,
    expiry_date DATE,
    quantity NUMERIC(19,3) NOT NULL DEFAULT 0.000,
    unit_cost NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE stock_reservations (
    id UUID PRIMARY KEY,
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    order_id UUID NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL,
    reserved_qty NUMERIC(19,3) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_reservation_idem_item UNIQUE (idempotency_key, inventory_item_id)
);

CREATE TABLE stock_movements (
    id UUID PRIMARY KEY,
    inventory_item_id UUID NOT NULL REFERENCES inventory_items(id),
    location_id UUID NOT NULL,
    sku VARCHAR(80) NOT NULL,
    movement_type VARCHAR(30) NOT NULL,
    delta_qty NUMERIC(19,3) NOT NULL,
    balance_after NUMERIC(19,3) NOT NULL,
    unit_cost NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    reference_type VARCHAR(40),
    reference_id UUID,
    notes VARCHAR(400),
    actor_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE stock_transfers (
    id UUID PRIMARY KEY,
    transfer_number VARCHAR(50) NOT NULL UNIQUE,
    from_location_id UUID NOT NULL,
    from_location_type VARCHAR(20) NOT NULL DEFAULT 'WAREHOUSE',
    to_location_id UUID NOT NULL,
    to_location_type VARCHAR(20) NOT NULL DEFAULT 'STORE',
    variant_id UUID,
    sku VARCHAR(80) NOT NULL,
    quantity NUMERIC(19,3) NOT NULL,
    unit_cost NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_TRANSIT',
    dispatched_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    received_at TIMESTAMPTZ,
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

CREATE TABLE processed_events (
    event_id UUID PRIMARY KEY,
    consumer_group VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
