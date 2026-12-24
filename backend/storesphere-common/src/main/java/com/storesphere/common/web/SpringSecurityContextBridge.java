package com.storesphere.common.web;

import com.storesphere.common.security.UserContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * Populates Spring SecurityContextHolder from verified UserContext headers when Spring Security is active.
 */
final class SpringSecurityContextBridge {

    private SpringSecurityContextBridge() {
    }

    static void bind(UserContext ctx) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        ctx.roles().forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name())));
        ctx.permissions().forEach(perm -> authorities.add(new SimpleGrantedAuthority(perm)));

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(ctx.userId().toString(), null, authorities);
        auth.setDetails(ctx);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    static void clear() {
        SecurityContextHolder.clearContext();
    }
}
