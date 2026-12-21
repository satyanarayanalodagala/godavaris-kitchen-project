package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.ResetPasswordRequest;

public interface PasswordResetService {

    void forgotPassword(String email);

    void resetPassword(
            ResetPasswordRequest request
    );
}