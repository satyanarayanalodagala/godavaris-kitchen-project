package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.AccessControlRuleType;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessControlRuleResponse {
    private Long id;
    private AccessControlRuleType ruleType;
    private String targetValue;
    private String reason;
    private boolean active;
    private LocalDateTime expiresAt;
    private String createdBy;
    private LocalDateTime createdAt;
}