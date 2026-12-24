package com.storesphere.common.security;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable authenticated principal and store-authorization context for the active request.
 */
public record UserContext(
        UUID userId,
        UUID organizationId,
        UUID activeStoreId,
        Set<StoreSphereRole> roles,
        Set<String> permissions,
        Set<UUID> allowedStoreIds,
        boolean globalStoreAccess
) {
    public UserContext {
        roles = roles == null ? Set.of() : Collections.unmodifiableSet(roles);
        permissions = permissions == null ? Set.of() : Collections.unmodifiableSet(permissions);
        allowedStoreIds = allowedStoreIds == null ? Set.of() : Collections.unmodifiableSet(allowedStoreIds);
    }

    public boolean hasRole(StoreSphereRole role) {
        return roles.contains(role);
    }

    public boolean hasPermission(String permissionCode) {
        return roles.contains(StoreSphereRole.SUPER_ADMIN) || permissions.contains(permissionCode);
    }

    public boolean hasStoreAccess(UUID storeId) {
        if (storeId == null) {
            return false;
        }
        if (globalStoreAccess || roles.contains(StoreSphereRole.SUPER_ADMIN) || roles.contains(StoreSphereRole.ORG_ADMIN)) {
            return true;
        }
        return allowedStoreIds.contains(storeId);
    }
}
