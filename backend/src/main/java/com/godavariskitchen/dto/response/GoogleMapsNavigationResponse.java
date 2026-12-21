package com.godavariskitchen.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GoogleMapsNavigationResponse {
    private Long assignmentId;
    private String deliveryCode;
    private String navigationStage;
    private String originLabel;
    private Double originLatitude;
    private Double originLongitude;
    private String destinationLabel;
    private String destinationAddress;
    private String destinationLandmark;
    private Double destinationLatitude;
    private Double destinationLongitude;
    private Double estimatedDistanceKm;
    private Integer estimatedArrivalMinutes;
    private String turnByTurnNavigationUrl;
    private String routePreviewUrl;
}