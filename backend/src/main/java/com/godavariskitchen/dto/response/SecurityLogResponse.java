package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.SecurityEventType;
import com.godavariskitchen.enums.SecuritySeverity;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SecurityLogResponse {
    private Long id;
    private SecurityEventType eventType;
    private String userEmail;
    private String ipAddress;
    private String endpoint;
    private SecuritySeverity severity;
    private String details;
    private LocalDateTime occurredAt;
}