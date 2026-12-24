package com.storesphere.auth.controller;

import com.storesphere.auth.dto.AuthDtos.*;
import com.storesphere.auth.entity.VerificationToken;
import com.storesphere.auth.security.RsaKeyService;
import com.storesphere.auth.service.AuthDomainService;
import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.security.UserContextHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class AuthController {

    private final AuthDomainService authService;
    private final RsaKeyService rsaKeyService;

    public AuthController(AuthDomainService authService, RsaKeyService rsaKeyService) {
        this.authService = authService;
        this.rsaKeyService = rsaKeyService;
    }

    @GetMapping({"/.well-known/jwks.json", "/api/v1/auth/.well-known/jwks.json"})
    public Map<String, Object> jwks() {
        return rsaKeyService.toJwkSet();
    }

    @PostMapping("/api/v1/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserSummary> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request), "Account created. Check email for verification OTP.");
    }

    @PostMapping("/api/v1/auth/verify-email")
    public ApiResponse<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        authService.verifyEmail(request);
        return ApiResponse.accepted("Email verified successfully.");
    }

    @PostMapping("/api/v1/auth/resend-otp")
    public ApiResponse<Void> resendOtp(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.resendOtp(request.email(), VerificationToken.TokenType.EMAIL_VERIFY);
        return ApiResponse.accepted("Verification OTP dispatched.");
    }

    @PostMapping("/api/v1/auth/login")
    public ApiResponse<AuthTokenResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.ok(authService.login(request, servletRequest.getRemoteAddr()));
    }

    @PostMapping("/api/v1/auth/refresh")
    public ApiResponse<AuthTokenResponse> refresh(
            @Valid @RequestBody RefreshRequest request,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.ok(authService.refresh(request, servletRequest.getRemoteAddr()));
    }

    @PostMapping("/api/v1/auth/logout")
    public ApiResponse<Void> logout(
            @RequestBody(required = false) LogoutRequest request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader
    ) {
        String bearer = extractBearer(authHeader);
        LogoutRequest safeReq = request != null
                ? new LogoutRequest(request.refreshToken(), request.accessToken() != null ? request.accessToken() : bearer)
                : new LogoutRequest(null, bearer);
        authService.logout(safeReq);
        return ApiResponse.accepted("Logged out successfully.");
    }

    @PostMapping("/api/v1/auth/logout-all")
    public ApiResponse<Void> logoutAll(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader
    ) {
        UUID userId = UserContextHolder.requireCurrent().userId();
        authService.logoutAll(userId, extractBearer(authHeader));
        return ApiResponse.accepted("All active sessions revoked.");
    }

    @PostMapping("/api/v1/auth/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ApiResponse.accepted("If the email exists, a password reset OTP has been sent.");
    }

    @PostMapping("/api/v1/auth/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.accepted("Password updated and active sessions revoked.");
    }

    @GetMapping("/api/v1/auth/sessions")
    public ApiResponse<List<SessionResponse>> sessions() {
        UUID userId = UserContextHolder.requireCurrent().userId();
        return ApiResponse.ok(authService.listActiveSessions(userId));
    }

    @DeleteMapping("/api/v1/auth/sessions/{id}")
    public ApiResponse<Void> revokeSession(@PathVariable UUID id) {
        UUID userId = UserContextHolder.requireCurrent().userId();
        authService.revokeSession(userId, id);
        return ApiResponse.accepted("Session revoked.");
    }

    private String extractBearer(String header) {
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        return null;
    }
}
