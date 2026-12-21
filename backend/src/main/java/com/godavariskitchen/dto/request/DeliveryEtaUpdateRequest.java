package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DeliveryEtaUpdateRequest {

    @NotNull(message = "Estimated arrival minutes is required")
    @Min(value = 1, message = "ETA must be at least 1 minute")
    private Integer estimatedArrivalMinutes;

    private Double remainingDistanceKm;

    private String trafficReason;
}