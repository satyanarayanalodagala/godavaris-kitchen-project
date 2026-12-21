package com.godavariskitchen.dto.response;

import java.util.Map;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KitchenPerformanceResponse {
    private String evaluationWindow;
    private Integer slaTargetMinutes;
    private Long totalCompletedTickets;
    private Long onTimeTicketsCount;
    private Long delayedTicketsCount;
    private Double slaCompliancePercentage;
    private Double averagePrepMinutes;
    private Long fastestPrepMinutes;
    private Long slowestPrepMinutes;
    private String performanceRating;
    private Map<String, Long> chefCompletedOrders;
    private Map<String, Double> stationAveragePrepMinutes;
}