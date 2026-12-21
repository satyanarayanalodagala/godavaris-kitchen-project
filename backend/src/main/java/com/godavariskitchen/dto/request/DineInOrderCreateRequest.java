package com.godavariskitchen.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DineInOrderCreateRequest {

    @NotNull(message = "Table ID is required for dine-in order creation")
    private Long tableId;

    private Long reservationId;

    private Long customerId;

    @NotEmpty(message = "Order must contain at least one menu item")
    @Valid
    private List<DineInOrderItemRequest> items;

    private String specialInstructions;
}