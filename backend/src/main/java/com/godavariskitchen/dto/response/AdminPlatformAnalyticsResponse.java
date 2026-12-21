package com.godavariskitchen.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminPlatformAnalyticsResponse {
    private long totalRegisteredCustomers;
    private long totalManagers;
    private long totalDeliveryPartners;
    private long totalOrdersAllTime;
    private BigDecimal totalRevenueAllTime;
    private BigDecimal averageOrderValue;
    private double orderCompletionRatePercentage;
    private Map<String, Long> usersByRole;
}