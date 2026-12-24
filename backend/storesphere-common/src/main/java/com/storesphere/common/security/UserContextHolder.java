package com.storesphere.common.security;

import com.storesphere.common.exception.ForbiddenException;
import com.storesphere.common.exception.UnauthorizedException;

import java.util.Optional;
import java.util.UUID;

/**
 * ThreadLocal holder for the current authenticated UserContext.
 */
public final class UserContextHolder {

    private static final ThreadLocal<UserContext> HOLDER = new ThreadLocal<>();

    private UserContextHolder() {
    }

    public static void set(UserContext context) {
        HOLDER.set(context);
    }

    public static Optional<UserContext> get() {
        return Optional.ofNullable(HOLDER.get());
    }

    public static UserContext requireCurrent() {
        return get().orElseThrow(() -> new UnauthorizedException("AUTH_CONTEXT_MISSING", "Authenticated user context is missing."));
    }

    public static void requireStoreAccess(UUID storeId) {
        UserContext ctx = requireCurrent();
        if (!ctx.hasStoreAccess(storeId)) {
            throw new ForbiddenException("STORE_ACCESS_DENIED", "You do not have access to store '" + storeId + "'.");
        }
    }

    public static void clear() {
        HOLDER.remove();
    }
}
