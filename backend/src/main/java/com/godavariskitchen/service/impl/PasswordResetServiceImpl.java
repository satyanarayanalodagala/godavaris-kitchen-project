package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.ResetPasswordRequest;
import com.godavariskitchen.entity.PasswordResetToken;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.PasswordResetTokenRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.EmailService;
import com.godavariskitchen.service.PasswordResetService;

@Service
public class PasswordResetServiceImpl implements PasswordResetService {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.password-reset-url}")
    private String passwordResetUrl;

    public PasswordResetServiceImpl(
            PasswordResetTokenRepository passwordResetTokenRepository,
            UserRepository userRepository,
            EmailService emailService,
            PasswordEncoder passwordEncoder) {

        this.passwordResetTokenRepository =
                passwordResetTokenRepository;

        this.userRepository =
                userRepository;

        this.emailService =
                emailService;

        this.passwordEncoder =
                passwordEncoder;
    }

    // ==========================================
    // FORGOT PASSWORD
    // ==========================================

    @Override
    @Transactional
    public void forgotPassword(String email) {

        String normalizedEmail =
                email.trim().toLowerCase();

        /*
         * Do not reveal whether the email exists.
         * This prevents user/account enumeration.
         */

        User user =
                userRepository.findByEmail(normalizedEmail)
                        .orElse(null);

        if (user == null) {
            return;
        }

        // GENERATE NEW RESET TOKEN

        String token =
                UUID.randomUUID().toString();

        LocalDateTime now =
                LocalDateTime.now();

        LocalDateTime expiry =
                now.plusHours(1);

        // REUSE EXISTING TOKEN ROW

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findByUser(user)
                        .orElse(null);

        if (resetToken != null) {

            resetToken.setToken(token);
            resetToken.setCreatedAt(now);
            resetToken.setExpiresAt(expiry);
            resetToken.setUsed(false);

        } else {

            resetToken =
                    PasswordResetToken.builder()
                            .token(token)
                            .user(user)
                            .expiresAt(expiry)
                            .used(false)
                            .createdAt(now)
                            .build();
        }

        passwordResetTokenRepository.save(resetToken);

        // ==========================================
        // IDENTIFY ACCOUNT ROLE
        // ==========================================

        String role =
                String.valueOf(user.getRole());

        // ==========================================
        // IDENTIFY CORRECT LOGIN PORTAL
        // ==========================================

        boolean isStaff =
                "ADMIN".equalsIgnoreCase(role)
                || "MANAGER".equalsIgnoreCase(role)
                || "RESTAURANT_MANAGER".equalsIgnoreCase(role)
                || "DELIVERY_PARTNER".equalsIgnoreCase(role)
                || "DELIVERY".equalsIgnoreCase(role);

        String portal =
                isStaff ? "staff" : "customer";

        // ==========================================
        // CREATE ROLE-BASED PASSWORD RESET LINK
        // ==========================================

        String resetLink =
                passwordResetUrl
                        + "?token="
                        + token
                        + "&portal="
                        + portal;

        // ==========================================
        // SEND RESET EMAIL
        // ==========================================

        emailService.sendPasswordResetEmail(
                user.getEmail(),
                resetLink);
    }

    // ==========================================
    // RESET PASSWORD
    // ==========================================

    @Override
    @Transactional
    public void resetPassword(
            ResetPasswordRequest request) {

        // VALIDATE PASSWORDS

        if (!request.getNewPassword()
                .equals(request.getConfirmPassword())) {

            throw new RuntimeException(
                    "New Password and Confirm Password do not match");
        }

        // VALIDATE RESET TOKEN INPUT

        String token =
                request.getToken().trim();

        if (token.isEmpty()) {

            throw new RuntimeException(
                    "Invalid password reset token");
        }

        // FIND RESET TOKEN

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findByToken(token)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Invalid password reset token"));

        // CHECK TOKEN ALREADY USED

        if (resetToken.isUsed()) {

            throw new RuntimeException(
                    "Password reset token has already been used");
        }

        // CHECK TOKEN EXPIRATION

        if (resetToken.getExpiresAt()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Password reset token has expired");
        }

        // GET USER

        User user =
                resetToken.getUser();

        if (user == null) {

            throw new RuntimeException(
                    "Invalid password reset token");
        }

        // UPDATE PASSWORD

        user.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()));

        user.setUpdatedAt(
                LocalDateTime.now());

        userRepository.save(user);

        // INVALIDATE TOKEN

        resetToken.setUsed(true);

        passwordResetTokenRepository.save(
                resetToken);

        // SEND PASSWORD RESET CONFIRMATION EMAIL

        emailService.sendPasswordResetConfirmationEmail(
                user.getEmail());
    }
}