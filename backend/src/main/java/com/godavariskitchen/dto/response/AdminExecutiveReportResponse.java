package com.godavariskitchen.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminExecutiveReportResponse {
    private String reportType;
    private LocalDate startDate;
    private LocalDate endDate;
    private long totalUsers;
    private long totalOrders;
    private long completedOrders;
    private long cancelledOrders;
    private BigDecimal grossRevenue;
    private BigDecimal totalGstCollected;
    private BigDecimal netRevenue;
    private Map<String, Long> ordersByStatus;
}