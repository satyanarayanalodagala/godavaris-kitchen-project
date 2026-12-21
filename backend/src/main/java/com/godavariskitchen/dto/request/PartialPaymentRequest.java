package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import com.godavariskitchen.enums.PaymentMode;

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
public class PartialPaymentRequest {

    @NotNull(message = "Installment payment amount is required")
    @DecimalMin(value = "1.00", message = "Amount must be at least ₹1.00")
    private BigDecimal installmentAmount;

    @NotNull(message = "Payment mode is required")
    private PaymentMode paymentMode;

    private String razorpayPaymentId;
    private String razorpaySignature;
    private String upiVpaOrCardLast4;
    private String note;
}