package com.godavariskitchen.dto.response;

import java.util.List;

import com.godavariskitchen.enums.KitchenOrderStatus;
import com.godavariskitchen.enums.KitchenPriority;
import com.godavariskitchen.enums.KitchenStation;
import com.godavariskitchen.enums.PaymentOrderType;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KitchenTicketResponse {
    private Long id;
    private String kotNumber;
    private Long referenceOrderId;
    private PaymentOrderType orderType;
    private String tableNumber;
    private String customerName;
    private String customerPhone;
    private String orderItemsSummary;
    private Integer itemCount;
    private KitchenOrderStatus status;
    private KitchenPriority priority;
    private KitchenStation station;
    private Integer queuePosition;
    private String assignedChef;
    private String packedBy;
    private String servedBy;
    private String kitchenNotes;
    private Integer estimatedPrepMinutes;
    private Long remainingMinutes;
    private String estimatedCompletionAt;
    private String acceptedAt;
    private String preparingStartedAt;
    private String readyAt;
    private String packedAt;
    private String servedAt;
    private String completedAt;
    private Long actualPrepMinutes;
    private Boolean slaBreached;
    private String createdAt;
    private String updatedAt;
    private List<KitchenTimelineEventResponse> timeline;
}