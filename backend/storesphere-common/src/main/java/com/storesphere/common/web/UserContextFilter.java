package com.storesphere.common.web;

import com.storesphere.common.security.StoreSphereRole;
import com.storesphere.common.security.UserContext;
import com.storesphere.common.security.UserContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.ClassUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Populates UserContextHolder from validated gateway identity headers and always clears it after request completion.
 */
public class UserContextFilter extends OncePerRequestFilter {

    private static final boolean SPRING_SECURITY_PRESENT = ClassUtils.isPresent(
            "org.springframework.security.core.context.SecurityContextHolder",
            UserContextFilter.class.getClassLoader()
    );

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            String rawUserId = request.getHeader(StoreSphereHeaders.USER_ID);
            if (rawUserId != null && !rawUserId.isBlank()) {
                UUID userId = parseUuidSafe(rawUserId);
                if (userId != null) {
                    UUID orgId = parseUuidSafe(request.getHeader(StoreSphereHeaders.ORG_ID));
                    UUID activeStoreId = parseUuidSafe(request.getHeader(StoreSphereHeaders.STORE_ID));
                    Set<StoreSphereRole> roles = parseRoles(request.getHeader(StoreSphereHeaders.USER_ROLES));
                    Set<String> perms = parseCsv(request.getHeader(StoreSphereHeaders.USER_PERMISSIONS));

                    String storesHeader = request.getHeader(StoreSphereHeaders.USER_STORES);
                    boolean globalAccess = "*".equals(storesHeader != null ? storesHeader.trim() : null);
                    Set<UUID> allowedStores = globalAccess ? Set.of() : parseUuidSet(storesHeader);

                    UserContext ctx = new UserContext(
                            userId,
                            orgId,
                            activeStoreId,
                            roles,
                            perms,
                            allowedStores,
                            globalAccess
                    );
                    UserContextHolder.set(ctx);
                    if (SPRING_SECURITY_PRESENT) {
                        SpringSecurityContextBridge.bind(ctx);
                    }
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            UserContextHolder.clear();
            if (SPRING_SECURITY_PRESENT) {
                SpringSecurityContextBridge.clear();
            }
        }
    }

    private UUID parseUuidSafe(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private Set<StoreSphereRole> parseRoles(String csv) {
        if (csv == null || csv.isBlank()) {
            return Set.of();
        }
        Set<StoreSphereRole> roles = new HashSet<>();
        for (String token : csv.split(",")) {
            String cleaned = token.trim();
            if (!cleaned.isEmpty()) {
                try {
                    roles.add(StoreSphereRole.valueOf(cleaned));
                } catch (IllegalArgumentException ignored) {
                    // Unknown roles are ignored defensively rather than trusting unmapped values.
                }
            }
        }
        return roles;
    }

    private Set<String> parseCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private Set<UUID> parseUuidSet(String csv) {
        if (csv == null || csv.isBlank()) {
            return Set.of();
        }
        Set<UUID> result = new HashSet<>();
        for (String token : csv.split(",")) {
            UUID parsed = parseUuidSafe(token);
            if (parsed != null) {
                result.add(parsed);
            }
        }
        return result;
    }
}
