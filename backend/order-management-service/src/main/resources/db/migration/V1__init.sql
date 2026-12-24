CREATE TABLE orders (
    id UUID PRIMARY KEY,
    order_number VARCHAR(50) NOT NULL UNIQUE,
    store_id UUID NOT NULL,
    customer_id UUID,
    customer_name VARCHAR(150),
    customer_state_code VARCHAR(2) NOT NULL DEFAULT '27',
    store_state_code VARCHAR(2) NOT NULL DEFAULT '27',
    pos_shift_id UUID,
    channel VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL UNIQUE,
    coupon_code VARCHAR(60),
    payment_method VARCHAR(30) NOT NULL DEFAULT 'UPI',
    tracking_number VARCHAR(80),
    subtotal NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    discount_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    tax_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    cgst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    sgst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    igst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    grand_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    cancellation_reason VARCHAR(400),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id),
    variant_id UUID,
    sku VARCHAR(80) NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    hsn_code VARCHAR(20),
    quantity NUMERIC(19,3) NOT NULL,
    cancelled_qty NUMERIC(19,3) NOT NULL DEFAULT 0.000,
    unit_price NUMERIC(19,4) NOT NULL,
    gst_rate NUMERIC(5,2) NOT NULL DEFAULT 18.00,
    cgst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    sgst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    igst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    line_total NUMERIC(19,4) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE order_status_history (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id),
    from_status VARCHAR(30),
    to_status VARCHAR(30) NOT NULL,
    reason VARCHAR(400),
    actor_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE pos_registers (
    id UUID PRIMARY KEY,
    store_id UUID NOT NULL,
    register_code VARCHAR(40) NOT NULL UNIQUE,
    label VARCHAR(120) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE pos_shifts (
    id UUID PRIMARY KEY,
    register_id UUID NOT NULL REFERENCES pos_registers(id),
    store_id UUID NOT NULL,
    cashier_id UUID NOT NULL,
    opening_cash NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    cash_sales NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    upi_card_sales NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    expected_cash NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    counted_cash NUMERIC(19,4),
    discrepancy NUMERIC(19,4),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    opened_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at TIMESTAMPTZ,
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
