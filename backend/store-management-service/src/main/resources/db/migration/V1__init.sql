CREATE TABLE stores (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    store_code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(180) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    state_code VARCHAR(2) NOT NULL,
    gstin VARCHAR(15) NOT NULL,
    phone VARCHAR(30),
    is_open BOOLEAN NOT NULL DEFAULT TRUE,
    allow_negative_stock BOOLEAN NOT NULL DEFAULT FALSE,
    default_tax_rate NUMERIC(5,2) NOT NULL DEFAULT 18.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE store_operating_hours (
    id UUID PRIMARY KEY,
    store_id UUID NOT NULL REFERENCES stores(id),
    day_of_week INT NOT NULL,
    open_time TIME NOT NULL,
    close_time TIME NOT NULL,
    closed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE store_activities (
    id UUID PRIMARY KEY,
    store_id UUID NOT NULL REFERENCES stores(id),
    activity_type VARCHAR(60) NOT NULL,
    description VARCHAR(500) NOT NULL,
    actor_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
