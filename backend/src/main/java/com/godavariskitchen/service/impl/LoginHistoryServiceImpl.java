package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.response.LoginHistoryResponse;
import com.godavariskitchen.entity.LoginHistory;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.LoginHistoryRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.LoginHistoryService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class LoginHistoryServiceImpl implements LoginHistoryService {

    private final LoginHistoryRepository loginHistoryRepository;
    private final UserRepository userRepository;

    // ==========================================
    // RECORD SUCCESSFUL LOGIN
    // ==========================================

    @Override
    @Transactional
    public void recordSuccessfulLogin(
            User user,
            String ipAddress,
            String userAgent) {

        LoginHistory loginHistory = LoginHistory.builder()
                .user(user)
                .loginTime(LocalDateTime.now())
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .loginStatus("SUCCESS")
                .failureReason(null)
                .build();

        loginHistoryRepository.save(loginHistory);
    }

    // ==========================================
    // RECORD FAILED LOGIN
    // ==========================================

    @Override
    @Transactional
    public void recordFailedLogin(
            User user,
            String ipAddress,
            String userAgent,
            String failureReason) {

        LoginHistory loginHistory = LoginHistory.builder()
                .user(user)
                .loginTime(LocalDateTime.now())
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .loginStatus("FAILED")
                .failureReason(failureReason)
                .build();

        loginHistoryRepository.save(loginHistory);
    }

    // ==========================================
    // GET LOGIN HISTORY
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<LoginHistoryResponse> getLoginHistory(
            String email,
            Pageable pageable) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        return loginHistoryRepository
                .findByUserOrderByLoginTimeDesc(user, pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // ENTITY → DTO
    // ==========================================

    private LoginHistoryResponse mapToResponse(
            LoginHistory loginHistory) {

        return LoginHistoryResponse.builder()
                .id(loginHistory.getId())
                .userId(loginHistory.getUser().getId())
                .email(loginHistory.getUser().getEmail())
                .loginTime(loginHistory.getLoginTime())
                .ipAddress(loginHistory.getIpAddress())
                .userAgent(loginHistory.getUserAgent())
                .loginStatus(loginHistory.getLoginStatus())
                .failureReason(loginHistory.getFailureReason())
                .build();
    }
}