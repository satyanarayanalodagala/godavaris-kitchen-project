package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.KitchenPriority;
import com.godavariskitchen.enums.KitchenStation;
import com.godavariskitchen.enums.PaymentOrderType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateKitchenTicketRequest {

    @NotNull(message = "referenceOrderId is required")
    private Long referenceOrderId;

    @NotNull(message = "orderType is required")
    private PaymentOrderType orderType;

    private String tableNumber;

    @NotBlank(message = "customerName is required")
    private String customerName;

    private String customerPhone;

    @NotBlank(message = "orderItemsSummary is required")
    private String orderItemsSummary;

    @NotNull(message = "itemCount is required")
    @Min(value = 1, message = "itemCount must be at least 1")
    private Integer itemCount;

    private KitchenPriority priority;
    private KitchenStation station;
    private String kitchenNotes;
    private Integer estimatedPrepMinutes;
}