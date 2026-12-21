package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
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
public class DeliveredStatusResponse {

    private Long deliveryId;
    private String trackingNumber;
    private Long customerId;
    private DeliveryStatus status;
    private Boolean delivered;
    private Boolean otpVerified;
    private String fullDeliveryAddress;
    private String deliveryZoneName;
    private Double distanceKm;
    private BigDecimal orderSubtotal;
    private BigDecimal totalDeliveryFee;
    private Long driverId;
    private String driverName;
    private String vehicleNumber;
    private String slaStatus;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime scheduledDeliveryTime;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime deliveredAt;

    private String statusSummary;
}