package com.godavariskitchen.dto.response;

import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KitchenQueueOverviewResponse {
    private Integer maxConcurrentOrders;
    private Integer defaultPrepMinutes;
    private Integer slaTargetMinutes;
    private Boolean acceptingNewOrders;
    private Boolean autoEscalateDelayedOrders;
    private String activeShiftRemark;
    private Integer activeTicketsInQueue;
    private Integer availableCapacitySlots;
    private List<KitchenTicketResponse> orderedActiveQueue;
}