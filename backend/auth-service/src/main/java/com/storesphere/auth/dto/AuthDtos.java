package com.storesphere.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 150) String fullName,
            @NotBlank @Email String email,
            String phone,
            @NotBlank @Size(min = 8, max = 100) String password,
            UUID organizationId
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            String deviceInfo
    ) {}

    public record RefreshRequest(
            @NotBlank String refreshToken,
            String deviceInfo
    ) {}

    public record LogoutRequest(
            String refreshToken,
            String accessToken
    ) {}

    public record VerifyEmailRequest(
            @NotBlank @Email String email,
            @NotBlank String otpCode
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank String otpCode,
            @NotBlank @Size(min = 8, max = 100) String newPassword
    ) {}

    public record AuthTokenResponse(
            String tokenType,
            String accessToken,
            long expiresInSeconds,
            String refreshToken,
            UserSummary user
    ) {}

    public record UserSummary(
            UUID userId,
            String email,
            String fullName,
            UUID organizationId,
            boolean emailVerified,
            List<String> roles,
            List<String> storeIds
    ) {}

    public record SessionResponse(
            UUID sessionId,
            String deviceInfo,
            String ipAddress,
            Instant createdAt,
            Instant expiresAt
    ) {}
}
