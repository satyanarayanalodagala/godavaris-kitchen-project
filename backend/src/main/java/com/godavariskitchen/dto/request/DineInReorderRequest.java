package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DineInReorderRequest {

    @NotNull(message = "Target table ID is required to place reorder")
    private Long tableId;

    private Long reservationId;

    private Long customerId;

    private String specialInstructions;
}