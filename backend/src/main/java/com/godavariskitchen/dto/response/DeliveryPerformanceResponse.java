package com.godavariskitchen.dto.response;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryPerformanceResponse {
    private long totalDeliveryOrders;
    private long successfullyDelivered;
    private long currentlyOutForDelivery;
    private long cancelledDeliveries;
    private double deliveryCompletionRatePercentage;
    private BigDecimal totalDeliveryFeesCollected;
    private BigDecimal deliveredOrdersGrossValue;
}