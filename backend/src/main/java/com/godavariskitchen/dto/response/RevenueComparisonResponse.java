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
public class RevenueComparisonResponse {
    private String comparisonTimeframe;
    private String currentPeriod;
    private long currentPeriodOrders;
    private BigDecimal currentPeriodRevenue;
    private String previousPeriod;
    private long previousPeriodOrders;
    private BigDecimal previousPeriodRevenue;
    private BigDecimal revenueDifference;
    private double percentageChange;
    private String trendDirection;
}