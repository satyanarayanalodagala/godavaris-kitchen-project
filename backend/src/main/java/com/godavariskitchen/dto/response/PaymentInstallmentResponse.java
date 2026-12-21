package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.PaymentMode;
import com.godavariskitchen.enums.PaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentInstallmentResponse {

    private Long id;
    private Integer installmentNumber;
    private BigDecimal amount;
    private PaymentMode paymentMode;
    private PaymentStatus status;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String note;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime paidAt;
}