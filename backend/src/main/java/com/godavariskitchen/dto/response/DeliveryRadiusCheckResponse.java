package com.godavariskitchen.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryRadiusCheckResponse {

    private String kitchenHubName;
    private Double kitchenLatitude;
    private Double kitchenLongitude;
    private Double destinationLatitude;
    private Double destinationLongitude;
    private String pincode;
    private Double distanceKm;
    private Double maxAllowedRadiusKm;
    private Boolean withinDeliveryRadius;
    private Long matchedZoneId;
    private String matchedZoneCode;
    private String matchedZoneName;
    private Integer estimatedDeliveryMinutes;
    private String serviceabilityMessage;
}