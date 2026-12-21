package com.godavariskitchen.service;

public interface EmailVerificationService {

    void createAndSendVerificationEmail(
            Long userId,
            String email
    );

    void verifyEmail(String token);
}