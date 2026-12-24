package com.storesphere.auth.security;

import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages RS256 signing keys and publishes RFC 7517 JWK Set metadata for API Gateway verification.
 */
@Component
public class RsaKeyService {

    private final String keyId = "storesphere-" + UUID.randomUUID().toString().substring(0, 8);
    private final RSAPublicKey publicKey;
    private final RSAPrivateKey privateKey;

    public RsaKeyService() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            this.publicKey = (RSAPublicKey) pair.getPublic();
            this.privateKey = (RSAPrivateKey) pair.getPrivate();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("RSA algorithm unavailable", ex);
        }
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }

    public RSAPrivateKey getPrivateKey() {
        return privateKey;
    }

    public String getKeyId() {
        return keyId;
    }

    public Map<String, Object> toJwkSet() {
        return Map.of(
                "keys", List.of(
                        Map.of(
                                "kty", "RSA",
                                "use", "sig",
                                "alg", "RS256",
                                "kid", keyId,
                                "n", base64UrlUnsigned(publicKey.getModulus()),
                                "e", base64UrlUnsigned(publicKey.getPublicExponent())
                        )
                )
        );
    }

    private String base64UrlUnsigned(BigInteger value) {
        byte[] bytes = value.toByteArray();
        if (bytes.length > 1 && bytes[0] == 0) {
            byte[] trimmed = new byte[bytes.length - 1];
            System.arraycopy(bytes, 1, trimmed, 0, trimmed.length);
            bytes = trimmed;
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
