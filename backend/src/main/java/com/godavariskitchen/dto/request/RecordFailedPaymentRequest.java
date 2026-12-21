package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordFailedPaymentRequest {

    @NotBlank(message = "Gateway failure code is required")
    private String failureCode; // e.g., INSUFFICIENT_FUNDS, GATEWAY_TIMEOUT, OTP_FAILED, BAD_REQUEST_ERROR

    @NotBlank(message = "Failure description is required")
    private String failureReason;

    private String razorpayPaymentId;
}