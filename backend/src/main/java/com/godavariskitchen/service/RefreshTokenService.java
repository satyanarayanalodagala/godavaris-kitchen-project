package com.godavariskitchen.service;

import com.godavariskitchen.dto.response.RefreshTokenResult;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.entity.UserSession;

public interface RefreshTokenService {

    RefreshTokenResult createSession(
            User user,
            boolean rememberMe,
            String ipAddress,
            String userAgent
    );

    UserSession validateRefreshToken(String refreshToken);

    void revokeSession(String refreshToken);

    void revokeAllSessions(User user);

    RefreshTokenResult rotateSession(
            String refreshToken,
            String ipAddress,
            String userAgent
    );
}