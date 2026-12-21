package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.AccessControlRuleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessControlRuleRequest {

    @NotNull(message = "Rule type is required")
    private AccessControlRuleType ruleType;

    @NotBlank(message = "Target value (IP address or user email) is required")
    @Size(max = 120)
    private String targetValue;

    @Size(max = 255)
    private String reason;

    @Builder.Default
    private Boolean active = true;

    private LocalDateTime expiresAt;
}