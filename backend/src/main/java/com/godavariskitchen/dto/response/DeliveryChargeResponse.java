package com.godavariskitchen.dto.response;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryChargeResponse {

    private String zoneCode;
    private String zoneName;
    private Double distanceKm;
    private BigDecimal orderSubtotal;
    private BigDecimal minOrderAmount;
    private BigDecimal freeDeliveryThreshold;
    private Boolean freeDeliveryEligible;
    private BigDecimal baseDeliveryFee;
    private BigDecimal distanceSurcharge;
    private BigDecimal packagingCharge;
    private BigDecimal cgstAmount;
    private BigDecimal sgstAmount;
    private BigDecimal totalDeliveryCharges;
    private BigDecimal payableOrderGrandTotal;
    private String breakdownNote;
}