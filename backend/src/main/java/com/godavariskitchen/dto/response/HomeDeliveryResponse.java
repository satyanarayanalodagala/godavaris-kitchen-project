package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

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
public class HomeDeliveryResponse {

    private Long id;
    private String trackingNumber;
    private Long orderOnlineId;
    private Long customerId;
    private Long addressId;
    private String fullDeliveryAddress;
    private String pincode;
    private Double destinationLatitude;
    private Double destinationLongitude;
    private Long deliveryZoneId;
    private String deliveryZoneName;
    private Double distanceKm;

    // Charges (#119)
    private BigDecimal orderSubtotal;
    private BigDecimal deliveryCharge;
    private BigDecimal packagingCharge;
    private BigDecimal taxAmount;
    private BigDecimal totalDeliveryFee;
    private Boolean freeDeliveryApplied;

    // Status & Scheduling (#120)
    private DeliveryStatus status;
    private Boolean scheduledDelivery;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime scheduledDeliveryTime;

    // Delivery Instructions (#121)
    private String deliveryInstructions;
    private Boolean contactlessDelivery;
    private String gatePassCode;
    private String alternatePhone;

    // Driver Assignment (#122)
    private Long driverId;
    private String driverName;
    private String driverPhone;
    private String vehicleNumber;

    // Live Tracking & ETA (#123 & #124)
    private Double currentDriverLatitude;
    private Double currentDriverLongitude;
    private String currentLocationLabel;
    private Double remainingDistanceKm;
    private Integer estimatedMinutesRemaining;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime estimatedArrivalTime;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime lastLocationUpdatedAt;

    // Delivery OTP (#126)
    private String deliveryOtp;
    private Boolean otpVerified;

    private String statusMessage;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime assignedAt;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime pickedUpAt;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime deliveredAt;

    // Delivery Timeline (#125)
    private List<DeliveryTimelineEventResponse> timeline;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime updatedAt;
}