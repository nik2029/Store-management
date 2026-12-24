CREATE TABLE invoices (
    id UUID PRIMARY KEY,
    invoice_number VARCHAR(60) NOT NULL UNIQUE,
    order_id UUID NOT NULL UNIQUE,
    order_number VARCHAR(60) NOT NULL,
    store_id UUID NOT NULL,
    store_name VARCHAR(180) NOT NULL,
    store_gstin VARCHAR(15) NOT NULL,
    store_state_code VARCHAR(2) NOT NULL,
    customer_id UUID,
    customer_name VARCHAR(180) NOT NULL,
    customer_email VARCHAR(180),
    customer_gstin VARCHAR(15),
    customer_state_code VARCHAR(2) NOT NULL,
    supply_type VARCHAR(20) NOT NULL,
    taxable_value NUMERIC(19,4) NOT NULL,
    cgst_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    sgst_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    igst_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    discount_total NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    grand_total NUMERIC(19,4) NOT NULL,
    pdf_s3_key VARCHAR(300),
    issued_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE invoice_lines (
    id UUID PRIMARY KEY,
    invoice_id UUID NOT NULL REFERENCES invoices(id),
    sku VARCHAR(80) NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    hsn_code VARCHAR(20) NOT NULL,
    quantity NUMERIC(19,3) NOT NULL,
    unit_price NUMERIC(19,4) NOT NULL,
    tax_inclusive BOOLEAN NOT NULL DEFAULT FALSE,
    gst_rate NUMERIC(5,2) NOT NULL,
    taxable_value NUMERIC(19,4) NOT NULL,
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

CREATE TABLE credit_debit_notes (
    id UUID PRIMARY KEY,
    note_number VARCHAR(60) NOT NULL UNIQUE,
    invoice_id UUID NOT NULL REFERENCES invoices(id),
    note_type VARCHAR(20) NOT NULL,
    taxable_amount NUMERIC(19,4) NOT NULL,
    cgst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    sgst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    igst_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    total_amount NUMERIC(19,4) NOT NULL,
    reason VARCHAR(400) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE gst_tax_rules (
    id UUID PRIMARY KEY,
    hsn_code VARCHAR(20) NOT NULL UNIQUE,
    description VARCHAR(200) NOT NULL,
    gst_rate NUMERIC(5,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE invoice_sequences (
    sequence_key VARCHAR(20) PRIMARY KEY,
    next_val BIGINT NOT NULL DEFAULT 1
);

CREATE TABLE processed_events (
    event_id UUID PRIMARY KEY,
    consumer_group VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
