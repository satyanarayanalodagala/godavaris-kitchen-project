package com.godavariskitchen.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class LoginHistoryResponse {

    // ==========================================
    // LOGIN HISTORY ID
    // ==========================================

    private Long id;

    // ==========================================
    // USER INFORMATION
    // ==========================================

    private Long userId;

    private String email;

    // ==========================================
    // LOGIN DETAILS
    // ==========================================

    private LocalDateTime loginTime;

    private String ipAddress;

    private String userAgent;

    // ==========================================
    // LOGIN RESULT
    // ==========================================

    private String loginStatus;

    private String failureReason;
}