package com.storesphere.auth.security;

import com.storesphere.auth.entity.AuthUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtIssuerService {

    private final RsaKeyService rsaKeyService;
    private final String issuer;
    private final long accessTtlSeconds;

    public JwtIssuerService(
            RsaKeyService rsaKeyService,
            @Value("${storesphere.auth.issuer:https://auth.storesphere.local}") String issuer,
            @Value("${storesphere.auth.access-ttl-seconds:900}") long accessTtlSeconds
    ) {
        this.rsaKeyService = rsaKeyService;
        this.issuer = issuer;
        this.accessTtlSeconds = accessTtlSeconds;
    }

    public String issueAccessToken(AuthUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(accessTtlSeconds);
        List<String> roles = splitCsv(user.getRolesCsv());
        List<String> permissions = splitCsv(user.getPermissionsCsv());
        List<String> storeIds = splitCsv(user.getStoreIdsCsv());

        return Jwts.builder()
                .header().keyId(rsaKeyService.getKeyId()).and()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("orgId", user.getOrganizationId().toString())
                .claim("roles", roles)
                .claim("permissions", permissions)
                .claim("storeIds", storeIds)
                .claim("ver", user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(rsaKeyService.getPrivateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public Claims parseAndVerify(String token) {
        return Jwts.parser()
                .verifyWith(rsaKeyService.getPublicKey())
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getAccessTtlSeconds() {
        return accessTtlSeconds;
    }

    private List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
