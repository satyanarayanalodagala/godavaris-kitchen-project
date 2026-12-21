package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.response.UserSessionResponse;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.entity.UserSession;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.repository.UserSessionRepository;
import com.godavariskitchen.service.SessionManagementService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

@Service
public class SessionManagementServiceImpl
        implements SessionManagementService {

    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;

    public SessionManagementServiceImpl(
            UserRepository userRepository,
            UserSessionRepository userSessionRepository) {

        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
    }

    // =========================================================
    // GET USER SESSIONS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<UserSessionResponse> getUserSessions(
            String email,
            String currentRefreshToken) {

        User user = findUserByEmail(email);

        String currentTokenHash = null;

        if (currentRefreshToken != null
                && !currentRefreshToken.isBlank()) {

            currentTokenHash = hashToken(currentRefreshToken);
        }

        final String finalCurrentTokenHash = currentTokenHash;

        return userSessionRepository.findByUser(user)
                .stream()
                .map(session ->
                        mapToResponse(
                                session,
                                finalCurrentTokenHash))
                .toList();
    }

    // =========================================================
    // REVOKE ONE SESSION
    // =========================================================

    @Override
    @Transactional
    public void revokeSession(
            String email,
            Long sessionId) {

        if (sessionId == null) {
            throw new IllegalArgumentException(
                    "Session ID is required");
        }

        User user = findUserByEmail(email);

        UserSession session =
                userSessionRepository
                        .findById(sessionId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Session not found"));

        /*
         * Security check:
         * A user can revoke only their own session.
         */
        if (session.getUser() == null
                || session.getUser().getId() == null
                || !session.getUser()
                        .getId()
                        .equals(user.getId())) {

            throw new IllegalArgumentException(
                    "You are not authorized to revoke this session");
        }

        /*
         * Idempotent operation.
         * Revoking an already revoked session does nothing.
         */
        if (Boolean.TRUE.equals(session.getRevoked())) {
            return;
        }

        session.setRevoked(true);
        session.setRevokedAt(LocalDateTime.now());

        userSessionRepository.save(session);
    }

    // =========================================================
    // REVOKE ALL OTHER SESSIONS
    // =========================================================

    @Override
    @Transactional
    public void revokeAllOtherSessions(
            String email,
            String currentRefreshToken) {

        if (currentRefreshToken == null
                || currentRefreshToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Current refresh token is required");
        }

        User user = findUserByEmail(email);

        String currentTokenHash =
                hashToken(currentRefreshToken);

        List<UserSession> sessions =
                userSessionRepository
                        .findByUserAndRevokedFalse(user);

        LocalDateTime now = LocalDateTime.now();

        for (UserSession session : sessions) {

            /*
             * Keep the current session active.
             */
            if (currentTokenHash.equals(
                    session.getRefreshTokenHash())) {

                continue;
            }

            session.setRevoked(true);
            session.setRevokedAt(now);
        }

        userSessionRepository.saveAll(sessions);
    }

    // =========================================================
    // FIND USER
    // =========================================================

    private User findUserByEmail(String email) {

        if (email == null || email.isBlank()) {

            throw new IllegalArgumentException(
                    "Email is required");
        }

        return userRepository
                .findByEmailIgnoreCase(email.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"));
    }

    // =========================================================
    // MAP ENTITY → RESPONSE
    // =========================================================

    private UserSessionResponse mapToResponse(
            UserSession session,
            String currentTokenHash) {

        boolean current =
                currentTokenHash != null
                        && currentTokenHash.equals(
                                session.getRefreshTokenHash());

        return UserSessionResponse.builder()
                .id(session.getId())
                .current(current)
                .rememberMe(session.getRememberMe())
                .revoked(session.getRevoked())
                .expiresAt(session.getExpiresAt())
                .createdAt(session.getCreatedAt())
                .lastUsedAt(session.getLastUsedAt())
                .ipAddress(session.getIpAddress())
                .userAgent(session.getUserAgent())
                .build();
    }

    // =========================================================
    // HASH REFRESH TOKEN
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