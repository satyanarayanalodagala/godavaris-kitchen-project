package com.godavariskitchen.dto.response;

import java.util.List;
import java.util.Map;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KitchenDashboardResponse {
    private String kitchenLocation;
    private String currentTimestampIst;
    private Boolean acceptingNewOrders;
    private Integer maxConcurrentOrders;
    private Integer activeLoadPercentage;
    private Long newOrdersCount;
    private Long acceptedOrdersCount;
    private Long preparingOrdersCount;
    private Long readyOrdersCount;
    private Long packedOrdersCount;
    private Long servedTodayCount;
    private Long urgentPriorityCount;
    private Long delayedOrdersCount;
    private Map<String, Long> stationLoadBreakdown;
    private List<KitchenTicketResponse> activeQueuePreview;
}