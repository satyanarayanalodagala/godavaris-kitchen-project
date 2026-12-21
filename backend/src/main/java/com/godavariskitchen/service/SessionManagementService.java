package com.godavariskitchen.service;

import com.godavariskitchen.dto.response.UserSessionResponse;

import java.util.List;

public interface SessionManagementService {

    List<UserSessionResponse> getUserSessions(
            String email,
            String currentRefreshToken
    );

    void revokeSession(
            String email,
            Long sessionId
    );

    void revokeAllOtherSessions(
            String email,
            String currentRefreshToken
    );
}