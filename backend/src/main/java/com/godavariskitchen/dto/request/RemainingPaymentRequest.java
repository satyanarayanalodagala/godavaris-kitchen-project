package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RemainingPaymentRequest {

    @NotNull(message = "Amount paid is required")
    @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
    private BigDecimal amountPaid;

    @NotBlank(message = "Payment method is required (UPI, CARD, CASH)")
    private String paymentMethod;

    private String transactionReference;
}