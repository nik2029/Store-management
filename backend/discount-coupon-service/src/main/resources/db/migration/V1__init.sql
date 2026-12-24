CREATE TABLE coupons (
    id UUID PRIMARY KEY,
    code VARCHAR(60) NOT NULL UNIQUE,
    title VARCHAR(180) NOT NULL,
    coupon_type VARCHAR(20) NOT NULL,
    discount_value NUMERIC(19,4) NOT NULL,
    max_discount_cap NUMERIC(19,4),
    scope VARCHAR(20) NOT NULL DEFAULT 'GLOBAL',
    scope_target_id UUID,
    min_order_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    usage_count INT NOT NULL DEFAULT 0,
    usage_limit INT NOT NULL DEFAULT 1000,
    per_customer_limit INT NOT NULL DEFAULT 5,
    starts_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE coupon_redemptions (
    id UUID PRIMARY KEY,
    coupon_id UUID NOT NULL REFERENCES coupons(id),
    order_id UUID NOT NULL,
    customer_id UUID,
    discount_amount NUMERIC(19,4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'LOCKED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_coupon_order UNIQUE (coupon_id, order_id)
);

CREATE TABLE promotion_rules (
    id UUID PRIMARY KEY,
    name VARCHAR(180) NOT NULL,
    promo_type VARCHAR(20) NOT NULL,
    discount_value NUMERIC(19,4) NOT NULL,
    min_order_amount NUMERIC(19,4) NOT NULL DEFAULT 0.0000,
    store_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    starts_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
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
