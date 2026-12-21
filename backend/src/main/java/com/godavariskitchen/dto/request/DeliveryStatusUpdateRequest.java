package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.DeliveryAssignmentStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DeliveryStatusUpdateRequest {

    @NotNull(message = "Target delivery status is required")
    private DeliveryAssignmentStatus status;

    private Double latitude;

    private Double longitude;

    private String note;
}