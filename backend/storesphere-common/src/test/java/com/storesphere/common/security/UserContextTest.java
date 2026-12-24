package com.storesphere.common.security;

import com.storesphere.common.exception.ForbiddenException;
import com.storesphere.common.web.StoreSphereHeaders;
import com.storesphere.common.web.UserContextFilter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserContextTest {

    @AfterEach
    void cleanup() {
        UserContextHolder.clear();
    }

    @Test
    void enforcesStoreLevelIsolationForStoreScopedRoles() {
        UUID allowedStore = UUID.randomUUID();
        UUID otherStore = UUID.randomUUID();
        UserContext manager = new UserContext(
                UUID.randomUUID(),
                UUID.randomUUID(),
                allowedStore,
                Set.of(StoreSphereRole.STORE_MANAGER),
                Set.of(Permission.ORDER_CREATE.name()),
                Set.of(allowedStore),
                false
        );

        assertThat(manager.hasStoreAccess(allowedStore)).isTrue();
        assertThat(manager.hasStoreAccess(otherStore)).isFalse();
        assertThat(manager.hasStoreAccess(null)).isFalse();

        UserContextHolder.set(manager);
        UserContextHolder.requireStoreAccess(allowedStore);
        assertThatThrownBy(() -> UserContextHolder.requireStoreAccess(otherStore))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void grantsGlobalStoreAccessToSuperAdminAndOrgAdmin() {
        UUID anyStore = UUID.randomUUID();
        UserContext orgAdmin = new UserContext(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                Set.of(StoreSphereRole.ORG_ADMIN),
                Set.of(),
                Set.of(),
                false
        );
        assertThat(orgAdmin.hasStoreAccess(anyStore)).isTrue();
    }

    @Test
    void userContextFilterPopulatesAndClearsThreadLocal() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader(StoreSphereHeaders.USER_ID, userId.toString());
        req.addHeader(StoreSphereHeaders.USER_ROLES, "STORE_MANAGER, UNKNOWN_ROLE");
        req.addHeader(StoreSphereHeaders.USER_STORES, storeId.toString());
        req.addHeader(StoreSphereHeaders.STORE_ID, storeId.toString());

        MockHttpServletResponse res = new MockHttpServletResponse();
        UserContextFilter filter = new UserContextFilter();

        filter.doFilter(req, res, (request, response) -> {
            UserContext ctx = UserContextHolder.requireCurrent();
            assertThat(ctx.userId()).isEqualTo(userId);
            assertThat(ctx.roles()).containsExactly(StoreSphereRole.STORE_MANAGER);
            assertThat(ctx.hasStoreAccess(storeId)).isTrue();
        });

        assertThat(UserContextHolder.get()).isEmpty();
    }
}
