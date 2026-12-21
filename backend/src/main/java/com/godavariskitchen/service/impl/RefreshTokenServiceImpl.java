package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.response.RefreshTokenResult;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.entity.UserSession;
import com.godavariskitchen.repository.UserSessionRepository;
import com.godavariskitchen.service.RefreshTokenService;

import jakarta.persistence.OptimisticLockException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final UserSessionRepository userSessionRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshTokenExpiration;

    @Value("${jwt.remember-me-expiration:2592000000}")
    private long rememberMeExpiration;

    public RefreshTokenServiceImpl(
            UserSessionRepository userSessionRepository) {

        this.userSessionRepository = userSessionRepository;
    }

    // =========================================================
    // CREATE SESSION
    // =========================================================

    @Override
    @Transactional
    public RefreshTokenResult createSession(
            User user,
            boolean rememberMe,
            String ipAddress,
            String userAgent) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User is required");
        }

        long expiration = rememberMe
                ? rememberMeExpiration
                : refreshTokenExpiration;

        if (expiration <= 0) {
            throw new IllegalStateException(
                    "Refresh token expiration must be greater than zero");
        }

        String rawRefreshToken = generateRefreshToken();

        String refreshTokenHash = hashToken(
                rawRefreshToken);

        LocalDateTime now = LocalDateTime.now();

        UserSession session = UserSession.builder()
                .user(user)
                .refreshTokenHash(refreshTokenHash)
                .rememberMe(rememberMe)
                .revoked(false)
                .expiresAt(
                        now.plusNanos(
                                expiration * 1_000_000L))
                .createdAt(now)
                .lastUsedAt(now)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .build();

        UserSession savedSession =
                userSessionRepository.save(session);

        return new RefreshTokenResult(
                savedSession,
                rawRefreshToken);
    }

    // =========================================================
    // VALIDATE REFRESH TOKEN
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public UserSession validateRefreshToken(
            String refreshToken) {

        if (refreshToken == null
                || refreshToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Refresh token is required");
        }

        String hash = hashToken(refreshToken);

        UserSession session =
                userSessionRepository
                        .findByRefreshTokenHash(hash)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Invalid refresh token"));

        if (Boolean.TRUE.equals(session.getRevoked())) {

            throw new IllegalArgumentException(
                    "Refresh token has been revoked");
        }

        if (session.getExpiresAt() == null
                || !session.getExpiresAt()
                .isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Refresh token has expired");
        }

        return session;
    }

    // =========================================================
    // ROTATE REFRESH TOKEN
    // =========================================================

    @Override
    @Transactional
    public RefreshTokenResult rotateSession(
            String refreshToken,
            String ipAddress,
            String userAgent) {

        UserSession oldSession =
                validateRefreshToken(refreshToken);

        User user = oldSession.getUser();

        if (user == null) {
            throw new IllegalStateException(
                    "Refresh token session has no associated user");
        }

        boolean rememberMe =
                Boolean.TRUE.equals(
                        oldSession.getRememberMe());

        LocalDateTime now = LocalDateTime.now();

        /*
         * Revoke the old refresh-token session.
         *
         * UserSession uses @Version so concurrent
         * updates to the same session are detected.
         */
        oldSession.setRevoked(true);
        oldSession.setRevokedAt(now);
        oldSession.setLastUsedAt(now);

        try {

            /*
             * Flush immediately so Hibernate performs
             * the optimistic-lock check now.
             */
            userSessionRepository.saveAndFlush(oldSession);

        } catch (ObjectOptimisticLockingFailureException
                 | OptimisticLockException exception) {

            throw new IllegalArgumentException(
                    "Refresh token has already been used");
        }

        /*
         * The old token is now invalid.
         *
         * Generate a completely new refresh token.
         */
        return createSession(
                user,
                rememberMe,
                ipAddress,
                userAgent);
    }

    // =========================================================
    // REVOKE ONE SESSION
    // =========================================================

    @Override
    @Transactional
    public void revokeSession(
            String refreshToken) {

        if (refreshToken == null
                || refreshToken.isBlank()) {

            return;
        }

        String hash = hashToken(refreshToken);

        userSessionRepository
                .findByRefreshTokenHash(hash)
                .ifPresent(session -> {

                    if (!Boolean.TRUE.equals(
                            session.getRevoked())) {

                        session.setRevoked(true);

                        session.setRevokedAt(
                                LocalDateTime.now());

                        userSessionRepository.save(
                                session);
                    }
                });
    }

    // =========================================================
    // REVOKE ALL USER SESSIONS
    // =========================================================

    @Override
    @Transactional
    public void revokeAllSessions(User user) {

        if (user == null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        userSessionRepository
                .findByUserAndRevokedFalse(user)
                .forEach(session -> {

                    session.setRevoked(true);
                    session.setRevokedAt(now);
                });
    }

    // =========================================================
    // GENERATE SECURE REFRESH TOKEN
    // =========================================================

    private String generateRefreshToken() {

        /*
         * 64 random bytes = 512 bits of randomness.
         */
        byte[] randomBytes = new byte[64];

        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    // =========================================================
    // SHA-256 HASH
    // =========================================================

    private String hashToken(String token) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash =
                    digest.digest(
                            token.getBytes(
                                    StandardCharsets.UTF_8));

            return Base64.getEncoder()
                    .encodeToString(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is not available",
                    exception);
        }
    }
}