package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.KitchenOrderStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class KitchenTimelineEventResponse {
    private Long id;
    private KitchenOrderStatus status;
    private String eventType;
    private String description;
    private String performedBy;
    private String eventTime;
}