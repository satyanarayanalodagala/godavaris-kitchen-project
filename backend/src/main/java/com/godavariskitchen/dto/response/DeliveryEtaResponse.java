package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.DeliveryStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryEtaResponse {

    private Long deliveryId;
    private String trackingNumber;
    private DeliveryStatus currentStatus;
    private Double remainingDistanceKm;
    private Integer kitchenPrepBufferMinutes;
    private Integer transitTimeMinutes;
    private Integer trafficBufferMinutes;
    private Integer estimatedMinutesRemaining;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime estimatedArrivalTime;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime scheduledDeliveryTime;

    private String etaSummary;
}