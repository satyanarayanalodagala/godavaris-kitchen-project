package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.PaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SignatureVerificationResponse {

    private Long paymentId;
    private String internalTransactionRef;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String algorithm;
    private Boolean signatureValid;
    private PaymentStatus updatedStatus;
    private String receiptNumber;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime verifiedAt;

    private String securityMessage;
}