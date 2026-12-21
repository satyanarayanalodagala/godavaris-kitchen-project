package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.util.List;

import com.godavariskitchen.enums.DeliveryAssignmentStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeliveryAssignmentResponse {
    private Long id;
    private String deliveryCode;
    private Long partnerId;
    private String partnerCode;
    private String partnerName;
    private String partnerPhone;
    private Long referenceOrderId;
    private String kotNumber;
    private String customerName;
    private String customerPhone;
    private String orderItemsSummary;
    private BigDecimal orderAmount;
    private Boolean cashOnDelivery;
    private BigDecimal codAmountToCollect;
    private String pickupAddress;
    private Double pickupLatitude;
    private Double pickupLongitude;
    private String dropAddress;
    private String dropLandmark;
    private Double dropLatitude;
    private Double dropLongitude;
    private Double liveLatitude;
    private Double liveLongitude;
    private String lastGpsPingAt;
    private String googleMapsNavigationUrl;
    private Double estimatedDistanceKm;
    private Integer estimatedArrivalMinutes;
    private Integer remainingMinutes;
    private String estimatedDeliveryAt;
    private DeliveryAssignmentStatus status;
    private String deliveryNotes;
    private String rejectionReason;
    private String deliveryOtp;
    private Boolean otpVerified;
    private String otpVerifiedAt;
    private BigDecimal deliveryFeeEarned;
    private BigDecimal tipAmount;
    private BigDecimal surgeBonus;
    private BigDecimal totalPayoutForTrip;
    private Integer customerRating;
    private String customerFeedback;
    private String assignedAt;
    private String acceptedAt;
    private String pickedUpAt;
    private String deliveredAt;
    private List<DeliveryTrackingLogResponse> trackingLogs;
}