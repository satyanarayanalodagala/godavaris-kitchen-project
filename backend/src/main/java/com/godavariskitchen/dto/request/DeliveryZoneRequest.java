package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryZoneRequest {

    @NotBlank(message = "Zone code is required")
    private String zoneCode;

    @NotBlank(message = "Zone name is required")
    private String zoneName;

    @NotBlank(message = "Covered pincodes are required (comma-separated)")
    private String coveredPincodes;

    @NotNull(message = "Minimum distance (km) is required")
    @DecimalMin(value = "0.0", message = "Minimum distance cannot be negative")
    private Double minDistanceKm;

    @NotNull(message = "Maximum distance (km) is required")
    @DecimalMin(value = "0.5", message = "Maximum distance must be at least 0.5 km")
    private Double maxDistanceKm;

    @NotNull(message = "Minimum order amount is required")
    @DecimalMin(value = "0.0", message = "Minimum order amount cannot be negative")
    private BigDecimal minOrderAmount;

    @NotNull(message = "Base delivery fee is required")
    @DecimalMin(value = "0.0", message = "Base delivery fee cannot be negative")
    private BigDecimal baseDeliveryFee;

    @NotNull(message = "Per-km charge is required")
    @DecimalMin(value = "0.0", message = "Per-km charge cannot be negative")
    private BigDecimal perKmCharge;

    @NotNull(message = "Free delivery threshold amount is required")
    @DecimalMin(value = "0.0", message = "Free delivery threshold cannot be negative")
    private BigDecimal freeDeliveryAboveAmount;

    @NotNull(message = "Estimated SLA minutes is required")
    @Min(value = 10, message = "Estimated minutes must be at least 10")
    private Integer estimatedMinutes;

    private Boolean active;
}