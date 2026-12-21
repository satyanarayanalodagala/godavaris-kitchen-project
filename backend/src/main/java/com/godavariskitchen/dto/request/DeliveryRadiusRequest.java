package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryRadiusRequest {

    @NotNull
    @DecimalMin("0.10")
    private java.math.BigDecimal maxDeliveryRadiusKm;

    @NotNull
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    private Double originLatitude;

    @NotNull
    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    private Double originLongitude;
}