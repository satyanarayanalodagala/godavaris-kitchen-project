package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.DeliveryAssignmentStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeliveryTrackingLogResponse {
    private Long id;
    private DeliveryAssignmentStatus status;
    private String eventType;
    private String description;
    private Double latitude;
    private Double longitude;
    private String performedBy;
    private String eventTime;
}