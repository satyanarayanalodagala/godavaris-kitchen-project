package com.godavariskitchen.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSessionResponse {

    private Long id;

    private Boolean current;

    private Boolean rememberMe;

    private Boolean revoked;

    private LocalDateTime expiresAt;

    private LocalDateTime createdAt;

    private LocalDateTime lastUsedAt;

    private String ipAddress;

    private String userAgent;
}