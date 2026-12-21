package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.KitchenStation;

import lombok.Data;

@Data
public class AcceptKitchenOrderRequest {
    private String assignedChef;
    private KitchenStation station;
    private Integer estimatedPrepMinutes;
    private String note;
}