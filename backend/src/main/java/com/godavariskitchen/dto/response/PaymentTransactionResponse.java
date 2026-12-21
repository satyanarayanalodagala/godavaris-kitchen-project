package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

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
public class PaymentTransactionResponse {

    // ==========================================
    // TRANSACTION DETAILS
    // ==========================================

    private Long id;
    private String internalTransactionRef;
    private String invoiceNumber;
    private String receiptNumber;

    // ==========================================
    // CUSTOMER DETAILS
    // ==========================================

    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;

    // ==========================================
    // ORDER AND PAYMENT DETAILS
    // ==========================================

    private PaymentOrderType orderType;
    private Long referenceOrderId;
    private PaymentMode paymentMode;
    private PaymentStatus status;
    private String currency;

    // ==========================================
    // GST AND AMOUNT BREAKDOWN
    // ==========================================

    private BigDecimal taxableAmount;
    private BigDecimal cgstAmount;
    private BigDecimal sgstAmount;
    private BigDecimal totalOrderAmount;

    // ==========================================
    // ADVANCE AND REMAINING PAYMENT
    // ==========================================

    private BigDecimal amountPaid;
    private BigDecimal balanceDue;

    // Exact amount required for the current checkout.
    // Null when no active checkout is available.
    private BigDecimal checkoutAmount;

    private BigDecimal totalRefundedAmount;
    private Boolean partialPaymentAllowed;

    // ==========================================
    // RAZORPAY CHECKOUT AND VERIFICATION
    // FEATURES #134, #137, #148
    // ==========================================

    private String razorpayKeyId;
    private String razorpayOrderId;
    private String razorpayPaymentId;

    // Retained for API compatibility.
    // Must not expose generated signatures or secrets.
    private String sandboxTestSignatureHint;

    private Boolean signatureVerified;
    private String gatewayMode;
    private String upiVpaOrCardLast4;

    // ==========================================
    // PAYMENT RETRY AND FAILURE INFORMATION
    // FEATURES #138, #142
    // ==========================================

    private Integer retryCount;

    @JsonFormat(
            pattern = "dd-MM-yyyy hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime lastRetryAt;

    private String failureCode;
    private String failureReason;

    // ==========================================
    // EMAIL INVOICE NOTIFICATION
    // FEATURE #145
    // ==========================================

    private Boolean emailInvoiceSent;

    @JsonFormat(
            pattern = "dd-MM-yyyy hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime emailInvoiceSentAt;

    // ==========================================
    // WHATSAPP CONFIRMATION
    // FEATURE #146
    // ==========================================

    private Boolean whatsappConfirmationSent;

    @JsonFormat(
            pattern = "dd-MM-yyyy hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime whatsappConfirmationSentAt;

    private String whatsappMessageId;

    // ==========================================
    // PAYMENT COMPLETION TIME
    // ==========================================

    @JsonFormat(
            pattern = "dd-MM-yyyy hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime paidAt;

    // ==========================================
    // INSTALLMENT AND REFUND HISTORY
    // ==========================================

    private List<PaymentInstallmentResponse> installments;
    private List<PaymentRefundResponse> refunds;

    // ==========================================
    // PAYMENT STATUS MESSAGE
    // ==========================================

    private String statusMessage;

    // ==========================================
    // AUDIT TIMESTAMPS — 12-HOUR FORMAT
    // ==========================================

    @JsonFormat(
            pattern = "dd-MM-yyyy hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime createdAt;

    @JsonFormat(
            pattern = "dd-MM-yyyy hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime updatedAt;
}