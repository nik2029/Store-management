package com.storesphere.auth.service;

import com.storesphere.auth.dto.AuthDtos.*;
import com.storesphere.auth.entity.AuthUser;
import com.storesphere.auth.entity.RefreshToken;
import com.storesphere.auth.entity.VerificationToken;
import com.storesphere.auth.repository.AuthUserRepository;
import com.storesphere.auth.repository.RefreshTokenRepository;
import com.storesphere.auth.repository.VerificationTokenRepository;
import com.storesphere.auth.security.JwtIssuerService;
import com.storesphere.common.exception.BadRequestException;
import com.storesphere.common.exception.ConflictException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.exception.UnauthorizedException;
import com.storesphere.common.security.DataMasker;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AuthDomainService {

    private static final Logger log = LoggerFactory.getLogger(AuthDomainService.class);
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);
    private static final Duration REFRESH_TTL = Duration.ofDays(7);
    private static final Duration OTP_TTL = Duration.ofMinutes(15);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AuthUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final VerificationTokenRepository verificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtIssuerService jwtIssuerService;
    private final StringRedisTemplate redisTemplate;
    private final OtpDispatchListener otpDispatchListener;

    @Value("${storesphere.auth.require-verified-email:true}")
    private boolean requireVerifiedEmail;

    public interface OtpDispatchListener {
        void onOtpGenerated(String email, VerificationToken.TokenType type, String rawCode);
    }

    public AuthDomainService(
            AuthUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            VerificationTokenRepository verificationTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtIssuerService jwtIssuerService,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            ObjectProvider<OtpDispatchListener> otpDispatchListenerProvider
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.verificationTokenRepository = verificationTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtIssuerService = jwtIssuerService;
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        this.otpDispatchListener = otpDispatchListenerProvider.getIfAvailable(
                () -> (email, type, code) -> log.info("Dispatched {} OTP to {}", type, DataMasker.maskEmail(email))
        );
    }

    @Transactional
    public UserSummary register(RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(req.email())) {
            throw new ConflictException("EMAIL_ALREADY_REGISTERED", "An account with this email already exists.");
        }

        AuthUser user = new AuthUser();
        user.setFullName(req.fullName().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPhone(req.phone());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setOrganizationId(req.organizationId() != null ? req.organizationId() : UUID.randomUUID());
        user.setRolesCsv("CUSTOMER");
        user.setStoreIdsCsv("*");
        user.setEmailVerified(false);
        user = userRepository.save(user);

        issueOtp(user, VerificationToken.TokenType.EMAIL_VERIFY);
        return toSummary(user);
    }

    @Transactional
    public void verifyEmail(VerifyEmailRequest req) {
        AuthUser user = findActiveUser(req.email());
        VerificationToken token = verificationTokenRepository
                .findTopByUserIdAndTokenTypeAndConsumedAtIsNullOrderByCreatedAtDesc(
                        user.getId(),
                        VerificationToken.TokenType.EMAIL_VERIFY
                )
                .orElseThrow(() -> new BadRequestException("OTP_NOT_FOUND", "No pending verification OTP found."));

        validateAndConsumeOtp(token, req.otpCode());
        user.setEmailVerified(true);
        userRepository.save(user);
    }

    @Transactional
    public void resendOtp(String email, VerificationToken.TokenType type) {
        AuthUser user = findActiveUser(email);
        issueOtp(user, type);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthTokenResponse login(LoginRequest req, String ipAddress) {
        AuthUser user = userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(req.email().trim())
                .orElseThrow(() -> new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password."));

        if (user.getStatus() == AuthUser.AccountStatus.SUSPENDED) {
            throw new UnauthorizedException("ACCOUNT_SUSPENDED", "Account is suspended. Contact your administrator.");
        }

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw new UnauthorizedException("ACCOUNT_LOCKED", "Too many failed login attempts. Try again later.");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(Instant.now().plus(LOCKOUT_DURATION));
                user.setStatus(AuthUser.AccountStatus.LOCKED);
                log.warn("Locked account {} after {} failed attempts", DataMasker.maskEmail(user.getEmail()), attempts);
            }
            userRepository.save(user);
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password.");
        }

        if (requireVerifiedEmail && !user.isEmailVerified()) {
            throw new UnauthorizedException("EMAIL_NOT_VERIFIED", "Please verify your email address before signing in.");
        }

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setStatus(AuthUser.AccountStatus.ACTIVE);
        userRepository.save(user);

        return issueTokensForUser(user, UUID.randomUUID(), req.deviceInfo(), ipAddress);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthTokenResponse refresh(RefreshRequest req, String ipAddress) {
        String hash = sha256Hex(req.refreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Refresh token is invalid."));

        // Family reuse detection: if an already-rotated/revoked token is replayed, revoke the entire session family.
        if (existing.isRevoked() || existing.getReplacedByTokenId() != null) {
            log.error("SECURITY ALERT: Refresh token replay detected for family={} user={}", existing.getTokenFamilyId(), existing.getUserId());
            refreshTokenRepository.revokeAllByFamilyId(existing.getTokenFamilyId());
            throw new UnauthorizedException("TOKEN_REUSE_DETECTED", "Refresh token reuse detected. All sessions in this family were revoked.");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Refresh token has expired.");
        }

        AuthUser user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new UnauthorizedException("USER_NOT_FOUND", "User no longer exists."));

        AuthTokenResponse rotated = issueTokensForUser(user, existing.getTokenFamilyId(), req.deviceInfo(), ipAddress);
        existing.setRevoked(true);
        RefreshToken replacement = refreshTokenRepository.findByTokenHash(sha256Hex(rotated.refreshToken())).orElse(null);
        if (replacement != null) {
            existing.setReplacedByTokenId(replacement.getId());
        }
        refreshTokenRepository.save(existing);
        return rotated;
    }

    @Transactional
    public void logout(LogoutRequest req) {
        if (req.refreshToken() != null && !req.refreshToken().isBlank()) {
            refreshTokenRepository.findByTokenHash(sha256Hex(req.refreshToken()))
                    .ifPresent(token -> {
                        token.setRevoked(true);
                        refreshTokenRepository.save(token);
                    });
        }
        if (req.accessToken() != null && !req.accessToken().isBlank()) {
            revokeAccessTokenInRedis(req.accessToken());
        }
    }

    @Transactional
    public void logoutAll(UUID userId, String accessToken) {
        refreshTokenRepository.revokeAllByUserId(userId);
        userRepository.findById(userId).ifPresent(user -> {
            user.setTokenVersion(user.getTokenVersion() + 1);
            userRepository.save(user);
        });
        if (accessToken != null && !accessToken.isBlank()) {
            revokeAccessTokenInRedis(accessToken);
        }
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest req) {
        userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(req.email().trim())
                .ifPresent(user -> issueOtp(user, VerificationToken.TokenType.PASSWORD_RESET));
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        AuthUser user = findActiveUser(req.email());
        VerificationToken token = verificationTokenRepository
                .findTopByUserIdAndTokenTypeAndConsumedAtIsNullOrderByCreatedAtDesc(
                        user.getId(),
                        VerificationToken.TokenType.PASSWORD_RESET
                )
                .orElseThrow(() -> new BadRequestException("OTP_NOT_FOUND", "No pending password reset OTP found."));

        validateAndConsumeOtp(token, req.otpCode());
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setStatus(AuthUser.AccountStatus.ACTIVE);
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> listActiveSessions(UUID userId) {
        return refreshTokenRepository.findAllByUserIdAndRevokedFalse(userId)
                .stream()
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .map(t -> new SessionResponse(t.getId(), t.getDeviceInfo(), t.getIpAddress(), t.getCreatedAt(), t.getExpiresAt()))
                .toList();
    }

    @Transactional
    public void revokeSession(UUID userId, UUID sessionId) {
        RefreshToken token = refreshTokenRepository.findById(sessionId)
                .filter(t -> t.getUserId().equals(userId))
                .orElseThrow(() -> ResourceNotFoundException.of("Session", sessionId));
        token.setRevoked(true);
        refreshTokenRepository.save(token);
    }

    private AuthTokenResponse issueTokensForUser(AuthUser user, UUID familyId, String deviceInfo, String ipAddress) {
        String accessToken = jwtIssuerService.issueAccessToken(user);
        String rawRefreshToken = UUID.randomUUID() + "." + UUID.randomUUID();

        RefreshToken refreshEntity = new RefreshToken();
        refreshEntity.setUserId(user.getId());
        refreshEntity.setTokenFamilyId(familyId);
        refreshEntity.setTokenHash(sha256Hex(rawRefreshToken));
        refreshEntity.setDeviceInfo(deviceInfo != null ? deviceInfo : "web-client");
        refreshEntity.setIpAddress(ipAddress);
        refreshEntity.setExpiresAt(Instant.now().plus(REFRESH_TTL));
        refreshTokenRepository.save(refreshEntity);

        return new AuthTokenResponse(
                "Bearer",
                accessToken,
                jwtIssuerService.getAccessTtlSeconds(),
                rawRefreshToken,
                toSummary(user)
        );
    }

    private void issueOtp(AuthUser user, VerificationToken.TokenType type) {
        String rawOtp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        VerificationToken token = new VerificationToken();
        token.setUserId(user.getId());
        token.setTokenType(type);
        token.setCodeHash(sha256Hex(rawOtp));
        token.setExpiresAt(Instant.now().plus(OTP_TTL));
        verificationTokenRepository.save(token);
        otpDispatchListener.onOtpGenerated(user.getEmail(), type, rawOtp);
    }

    private void validateAndConsumeOtp(VerificationToken token, String rawCode) {
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("OTP_EXPIRED", "Verification code has expired.");
        }
        if (!token.getCodeHash().equals(sha256Hex(rawCode.trim()))) {
            throw new BadRequestException("OTP_INVALID", "Verification code is incorrect.");
        }
        token.setConsumedAt(Instant.now());
        verificationTokenRepository.save(token);
    }

    private void revokeAccessTokenInRedis(String jwtToken) {
        if (redisTemplate == null) return;
        try {
            Claims claims = jwtIssuerService.parseAndVerify(jwtToken);
            String jti = claims.getId();
            Instant exp = claims.getExpiration().toInstant();
            Duration ttl = Duration.between(Instant.now(), exp);
            if (jti != null && !ttl.isNegative() && !ttl.isZero()) {
                redisTemplate.opsForValue().set("auth:revoked:" + jti, "1", ttl);
            }
        } catch (Exception ex) {
            log.debug("Skipping Redis revocation for already invalid/expired JWT: {}", ex.getMessage());
        }
    }

    private AuthUser findActiveUser(String email) {
        return userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(email.trim())
                .orElseThrow(() -> ResourceNotFoundException.of("User", DataMasker.maskEmail(email)));
    }

    private UserSummary toSummary(AuthUser u) {
        List<String> roles = Arrays.stream(u.getRolesCsv().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        List<String> stores = Arrays.stream(u.getStoreIdsCsv().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new UserSummary(u.getId(), u.getEmail(), u.getFullName(), u.getOrganizationId(), u.isEmailVerified(), roles, stores);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
