package com.godavariskitchen.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class AuditLogResponse {

    private Long id;

    private Long userId;

    private String userEmail;

    private String action;

    private String entityType;

    private Long entityId;

    private String description;

    private String ipAddress;

    private String userAgent;

    private String status;

    private LocalDateTime createdAt;
}