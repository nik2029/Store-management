CREATE TABLE products (
    id UUID PRIMARY KEY,
    category_id UUID,
    brand_name VARCHAR(120),
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(220) NOT NULL UNIQUE,
    description VARCHAR(2000),
    hsn_code VARCHAR(20),
    gst_rate NUMERIC(5,2) NOT NULL DEFAULT 18.00,
    tax_inclusive BOOLEAN NOT NULL DEFAULT TRUE,
    batch_tracked BOOLEAN NOT NULL DEFAULT FALSE,
    serial_tracked BOOLEAN NOT NULL DEFAULT FALSE,
    expiry_tracked BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE product_variants (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    sku VARCHAR(80) NOT NULL UNIQUE,
    barcode VARCHAR(80) UNIQUE,
    size VARCHAR(60),
    color VARCHAR(60),
    unit_code VARCHAR(20) NOT NULL DEFAULT 'PCS',
    cost_price NUMERIC(19,4) NOT NULL,
    retail_price NUMERIC(19,4) NOT NULL,
    wholesale_price NUMERIC(19,4) NOT NULL,
    low_stock_threshold INT NOT NULL DEFAULT 10,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE store_product_prices (
    id UUID PRIMARY KEY,
    variant_id UUID NOT NULL REFERENCES product_variants(id),
    store_id UUID NOT NULL,
    store_retail_price NUMERIC(19,4) NOT NULL,
    store_wholesale_price NUMERIC(19,4) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_store_variant_price UNIQUE (variant_id, store_id)
);

CREATE TABLE product_images (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    variant_id UUID,
    s3_key VARCHAR(300) NOT NULL,
    url VARCHAR(600) NOT NULL,
    content_type VARCHAR(80) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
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
