package com.godavariskitchen.service;

import com.godavariskitchen.dto.response.LoginHistoryResponse;
import com.godavariskitchen.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LoginHistoryService {

    void recordSuccessfulLogin(
            User user,
            String ipAddress,
            String userAgent
    );

    void recordFailedLogin(
            User user,
            String ipAddress,
            String userAgent,
            String failureReason
    );

    Page<LoginHistoryResponse> getLoginHistory(
            String email,
            Pageable pageable
    );
}