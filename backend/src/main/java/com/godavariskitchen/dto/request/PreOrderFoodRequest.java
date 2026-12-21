package com.godavariskitchen.dto.request;

import java.math.BigDecimal;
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
public class PreOrderFoodRequest {

    @NotNull(message = "Reservation ID is required for pre-ordering food")
    private Long reservationId;

    private Long customerId;

    @NotEmpty(message = "At least one menu item must be pre-ordered")
    @Valid
    private List<DineInOrderItemRequest> items;

    private BigDecimal advancePaidAmount;

    private String paymentMethod;

    private String specialInstructions;
}