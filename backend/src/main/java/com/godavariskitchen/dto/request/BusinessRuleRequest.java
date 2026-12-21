package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.BusinessRuleUnit;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessRuleRequest {

    @NotBlank(message = "Rule key is required")
    @Size(max = 80)
    private String ruleKey;

    @NotBlank(message = "Rule name is required")
    @Size(max = 120)
    private String ruleName;

    @NotNull(message = "Numeric value is required")
    @DecimalMin(value = "0.0", message = "Numeric value cannot be negative")
    private BigDecimal numericValue;

    @NotNull(message = "Unit is required")
    private BusinessRuleUnit unit;

    @Size(max = 255)
    private String description;

    @Builder.Default
    private Boolean active = true;
}