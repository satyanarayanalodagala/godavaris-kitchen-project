package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.PaymentMode;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentStatusResponse {

    // ==========================================
    // PAYMENT IDENTIFICATION
    // ==========================================

    private Long paymentId;
    private String internalTransactionRef;
    private String invoiceNumber;
    private String receiptNumber;

    // ==========================================
    // ORDER AND PAYMENT STATUS
    // ==========================================

    private PaymentOrderType orderType;
    private Long referenceOrderId;
    private PaymentMode paymentMode;
    private PaymentStatus status;

    // ==========================================
    // PAYMENT AMOUNT BREAKDOWN
    // ==========================================

    private BigDecimal totalOrderAmount;
    private BigDecimal amountPaid;
    private BigDecimal balanceDue;

    // Amount payable through the current checkout.
    // Null when no active checkout is available.
    private BigDecimal checkoutAmount;

    private BigDecimal totalRefundedAmount;

    // ==========================================
    // PAYMENT VERIFICATION
    // ==========================================

    private Boolean signatureVerified;

    // ==========================================
    // PAYMENT RETRY AND FAILURE DETAILS
    // ==========================================

    private Integer retryCount;
    private String failureCode;
    private String failureReason;

    // ==========================================
    // PAYMENT TIME — 12-HOUR FORMAT
    // ==========================================

    @JsonFormat(
            pattern = "dd-MM-yyyy hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime paidAt;

    // ==========================================
    // CUSTOMER-FRIENDLY STATUS SUMMARY
    // ==========================================

    private String statusSummary;
}