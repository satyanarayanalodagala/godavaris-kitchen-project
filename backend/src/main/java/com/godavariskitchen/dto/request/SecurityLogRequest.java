package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.SecurityEventType;
import com.godavariskitchen.enums.SecuritySeverity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SecurityLogRequest {

    @NotNull(message = "Event type is required")
    private SecurityEventType eventType;

    @Size(max = 120)
    private String userEmail;

    @Size(max = 60)
    private String ipAddress;

    @Size(max = 255)
    private String endpoint;

    @NotNull(message = "Severity is required")
    private SecuritySeverity severity;

    @Size(max = 500)
    private String details;
}