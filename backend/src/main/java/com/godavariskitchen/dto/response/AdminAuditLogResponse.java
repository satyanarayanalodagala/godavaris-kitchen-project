package com.godavariskitchen.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAuditLogResponse {
    private Long id;
    private String action;
    private String entityName;
    private String entityId;
    private String performedBy;
    private String details;
    private LocalDateTime timestamp;
}