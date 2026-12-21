package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefundPaymentRequest {

    // Optional: null means full remaining refundable balance
    @DecimalMin(value = "1.00", message = "Refund amount must be at least ₹1.00")
    private BigDecimal refundAmount;

    @NotBlank(message = "Refund reason is required")
    private String reason;

    private String initiatedBy;
}