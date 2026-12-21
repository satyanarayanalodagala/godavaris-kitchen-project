package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.KitchenPriority;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class KitchenPriorityRequest {

    @NotNull(message = "priority is required")
    private KitchenPriority priority;

    private Integer newQueuePosition;
    private String reason;
    private String updatedBy;
}