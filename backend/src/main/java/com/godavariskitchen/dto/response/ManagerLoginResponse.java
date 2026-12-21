package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManagerLoginResponse {
    private String message;
    private String accessToken;
    private String tokenType;
    private Long managerId;
    private String fullName;
    private String email;
    private String role;
    private LocalDateTime loggedInAt;
}