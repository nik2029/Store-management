package com.storesphere.common.security;

/**
 * The 11 enterprise RBAC roles defined for StoreSphere.
 */
public enum StoreSphereRole {
    SUPER_ADMIN(true),
    ORG_ADMIN(true),
    STORE_OWNER(false),
    STORE_MANAGER(false),
    INVENTORY_MANAGER(false),
    WAREHOUSE_MANAGER(false),
    CASHIER(false),
    SALES_EXECUTIVE(false),
    ACCOUNTANT(false),
    SUPPLIER(false),
    CUSTOMER(false);

    private final boolean globalScopeCapable;

    StoreSphereRole(boolean globalScopeCapable) {
        this.globalScopeCapable = globalScopeCapable;
    }

    public boolean isGlobalScopeCapable() {
        return globalScopeCapable;
    }
}
