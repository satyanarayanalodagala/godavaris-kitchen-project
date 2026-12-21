package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.DeliveryStatus;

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
public class DriverLocationUpdateRequest {

    @NotNull(message = "Current latitude is required")
    @DecimalMin(value = "-90.0")
    @DecimalMax(value = "90.0")
    private Double latitude;

    @NotNull(message = "Current longitude is required")
    @DecimalMin(value = "-180.0")
    @DecimalMax(value = "180.0")
    private Double longitude;

    private String currentLocationLabel;

    private Double speedKmph;

    // Optional transit status update: PICKED_UP, OUT_FOR_DELIVERY, ARRIVED_AT_DOORSTEP
    private DeliveryStatus transitStatus;
}