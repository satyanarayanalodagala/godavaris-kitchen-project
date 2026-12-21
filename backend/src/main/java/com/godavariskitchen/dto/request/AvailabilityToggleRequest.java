package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.DeliveryPartnerDutyStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AvailabilityToggleRequest {

    @NotNull(message = "Availability flag is required")
    private Boolean availableForOrders;

    private DeliveryPartnerDutyStatus dutyStatus;

    private Double currentLatitude;

    private Double currentLongitude;

    private String remark;
}