package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LiveGpsUpdateRequest {

    @NotNull(message = "Latitude is required")
    private Double latitude;

    @NotNull(message = "Longitude is required")
    private Double longitude;

    private Long activeAssignmentId;

    private Double speedKmph;

    private String locationLandmark;
}