package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignDeliveryRequest {

    @NotNull(message = "Delivery partner ID is required")
    private Long partnerId;

    @NotNull(message = "Reference order ID is required")
    private Long referenceOrderId;

    private String kotNumber;

    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotBlank(message = "Customer phone is required")
    private String customerPhone;

    @NotBlank(message = "Order items summary is required")
    private String orderItemsSummary;

    @NotNull(message = "Order amount is required")
    private BigDecimal orderAmount;

    private Boolean cashOnDelivery;

    private BigDecimal codAmountToCollect;

    @NotBlank(message = "Drop address is required")
    private String dropAddress;

    private String dropLandmark;

    private Double dropLatitude;

    private Double dropLongitude;

    private Double estimatedDistanceKm;

    private Integer estimatedArrivalMinutes;

    private BigDecimal deliveryFeeEarned;

    private BigDecimal surgeBonus;

    private BigDecimal tipAmount;

    private String deliveryNotes;
}