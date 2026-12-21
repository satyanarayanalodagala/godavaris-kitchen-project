package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.BusinessRuleUnit;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessRuleResponse {
    private Long id;
    private String ruleKey;
    private String ruleName;
    private BigDecimal numericValue;
    private BusinessRuleUnit unit;
    private String description;
    private boolean active;
    private LocalDateTime updatedAt;
}