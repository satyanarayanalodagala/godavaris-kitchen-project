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
public class DeliveryConfirmationResponse {

    private Long deliveryId;
    private String trackingNumber;
    private String proofOfDeliveryCode;
    private Long customerId;
    private DeliveryStatus status;
    private Boolean otpVerified;
    private Boolean customerConfirmedReceipt;
    private String fullDeliveryAddress;
    private String deliveredByDriver;
    private String vehicleNumber;
    private BigDecimal orderSubtotal;
    private BigDecimal totalDeliveryFee;
    private BigDecimal grandTotalPaid;
    private String doorstepPhotoUrl;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime deliveredAt;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime customerConfirmedAt;

    private String confirmationMessage;
}