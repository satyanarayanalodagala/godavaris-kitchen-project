package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class KitchenEtaRequest {

    @NotNull(message = "estimatedPrepMinutes is required")
    @Min(value = 1, message = "estimatedPrepMinutes must be at least 1")
    private Integer estimatedPrepMinutes;

    private String reason;
    private String updatedBy;
}