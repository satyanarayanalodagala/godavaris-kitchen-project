
package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.entity.EmailVerificationToken;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.EmailVerificationTokenRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.EmailService;
import com.godavariskitchen.service.EmailVerificationService;

@Service
public class EmailVerificationServiceImpl
        implements EmailVerificationService {

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    @Value("${app.verification-url}")
    private String verificationUrl;

    public EmailVerificationServiceImpl(
            EmailVerificationTokenRepository tokenRepository,
            UserRepository userRepository,
            EmailService emailService) {

        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    // ==========================================
    // CREATE AND SEND VERIFICATION EMAIL
    // FEATURE #244
    // ==========================================

    @Override
    @Transactional
    public void createAndSendVerificationEmail(
            Long userId,
            String email) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        // ==========================================
        // GENERATE NEW VERIFICATION TOKEN
        // ==========================================

        String token =
                UUID.randomUUID().toString();

        LocalDateTime now =
                LocalDateTime.now();

        LocalDateTime expiry =
                now.plusHours(24);

        // ==========================================
        // REUSE EXISTING TOKEN ROW
        // ==========================================

        EmailVerificationToken verificationToken =
                tokenRepository.findByUser(user)
                        .orElse(null);

        if (verificationToken != null) {

            verificationToken.setToken(token);
            verificationToken.setExpiresAt(expiry);
            verificationToken.setVerified(false);
            verificationToken.setCreatedAt(now);

        } else {

            verificationToken =
                    EmailVerificationToken.builder()
                            .token(token)
                            .user(user)
                            .expiresAt(expiry)
                            .verified(false)
                            .createdAt(now)
                            .build();
        }

        tokenRepository.save(verificationToken);

        // ==========================================
        // CREATE VERIFICATION LINK
        // ==========================================

        String link =
                verificationUrl
                        + "?token="
                        + token;

        // ==========================================
        // SEND VERIFICATION EMAIL
        // ==========================================

        emailService.sendVerificationEmail(
                user.getEmail(),
                link);
    }

    // ==========================================
    // VERIFY EMAIL
    // ==========================================

    @Override
    @Transactional
    public void verifyEmail(String token) {

        if (token == null || token.trim().isEmpty()) {

            throw new RuntimeException(
                    "Invalid verification token");
        }

        String normalizedToken =
                token.trim();

        // ==========================================
        // FIND VERIFICATION TOKEN
        // ==========================================

        EmailVerificationToken verificationToken =
                tokenRepository.findByToken(normalizedToken)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Invalid verification token"));

        // ==========================================
        // CHECK WHETHER TOKEN WAS ALREADY USED
        // ==========================================

        if (verificationToken.isVerified()) {

            throw new RuntimeException(
                    "Email is already verified");
        }

        // ==========================================
        // CHECK TOKEN EXPIRATION
        // ==========================================

        if (verificationToken.getExpiresAt()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Verification token has expired");
        }

        // ==========================================
        // GET USER
        // ==========================================

        User user =
                verificationToken.getUser();

        if (user == null) {

            throw new RuntimeException(
                    "Invalid verification token");
        }

        // ==========================================
        // MARK TOKEN AS VERIFIED
        // ==========================================

        verificationToken.setVerified(true);

        tokenRepository.save(verificationToken);

        // ==========================================
        // MARK USER EMAIL AS VERIFIED
        // ==========================================

        user.setEmailVerified(true);
        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);

        // ==========================================
        // SEND WELCOME EMAIL
        // FEATURE #245
        // ==========================================

        emailService.sendWelcomeEmail(
                user.getEmail());
    }
}
