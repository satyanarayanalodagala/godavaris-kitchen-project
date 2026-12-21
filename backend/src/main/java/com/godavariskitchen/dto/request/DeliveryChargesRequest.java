package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryChargesRequest {

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal baseDeliveryCharge;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal perKmDeliveryCharge;

    @DecimalMin("0.00")
    private BigDecimal freeDeliveryAboveAmount;
}