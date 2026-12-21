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
public class TotalRevenueResponse {
    private String periodStart;
    private String periodEnd;
    private long billableOrdersCount;
    private BigDecimal grossOrderRevenue;
    private BigDecimal capturedPaymentGatewayRevenue;
    private BigDecimal totalTaxCollected;
    private BigDecimal totalDiscountsGiven;
    private BigDecimal totalRefundedAmount;
    private BigDecimal netRevenue;
    private BigDecimal averageOrderValue;
    private String currency;
}