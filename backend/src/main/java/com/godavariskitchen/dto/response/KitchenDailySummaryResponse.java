package com.godavariskitchen.dto.response;

import java.util.Map;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KitchenDailySummaryResponse {
    private String summaryDate;
    private String branchName;
    private Long totalTicketsReceived;
    private Long completedOrdersCount;
    private Long activeOrdersCount;
    private Long cancelledOrdersCount;
    private Integer totalItemsPrepared;
    private Double averagePrepMinutes;
    private Long slaBreachedCount;
    private Map<String, Long> breakdownByOrderType;
    private Map<String, Long> breakdownByStation;
}