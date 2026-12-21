package com.godavariskitchen.dto.request;

import java.util.List;

import lombok.Data;

@Data
public class QueueManagementRequest {
    private List<Long> orderedTicketIds;
    private Integer maxConcurrentOrders;
    private Integer defaultPrepMinutes;
    private Integer slaTargetMinutes;
    private Boolean acceptingNewOrders;
    private Boolean autoEscalateDelayedOrders;
    private String activeShiftRemark;
    private Boolean autoBalanceQueue;
}