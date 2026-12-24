package com.storesphere.common.web;

/**
 * Canonical HTTP header names used across Nginx, API Gateway, and StoreSphere microservices.
 */
public final class StoreSphereHeaders {

    public static final String CORRELATION_ID = "X-Correlation-ID";
    public static final String STORE_ID = "X-Store-Id";
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String USER_ID = "X-User-Id";
    public static final String ORG_ID = "X-Org-Id";
    public static final String USER_ROLES = "X-User-Roles";
    public static final String USER_PERMISSIONS = "X-User-Permissions";
    public static final String USER_STORES = "X-User-Stores";

    private StoreSphereHeaders() {
    }
}
