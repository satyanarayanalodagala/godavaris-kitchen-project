package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.PaymentMode;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRetryRequest {

    // Optional: allow customer to switch mode on retry (e.g., Card -> UPI)
    private PaymentMode updatedPaymentMode;

    private String retryNote;
}