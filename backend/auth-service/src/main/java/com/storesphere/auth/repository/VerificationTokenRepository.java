package com.storesphere.auth.repository;

import com.storesphere.auth.entity.VerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, UUID> {
    Optional<VerificationToken> findTopByUserIdAndTokenTypeAndConsumedAtIsNullOrderByCreatedAtDesc(
            UUID userId,
            VerificationToken.TokenType tokenType
    );
}
