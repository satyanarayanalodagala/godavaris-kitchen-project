
package com.godavariskitchen.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.godavariskitchen.enums.PaymentMode;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payment_transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String internalTransactionRef;

    @Column(nullable = false, unique = true, length = 40)
    private String invoiceNumber;

    @Column(unique = true, length = 40)
    private String receiptNumber;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false, length = 120)
    private String customerName;

    @Column(nullable = false, length = 150)
    private String customerEmail;

    @Column(nullable = false, length = 20)
    private String customerPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentOrderType orderType;

    @Column(nullable = false)
    private Long referenceOrderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMode paymentMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(nullable = false, length = 10)
    private String currency;

    // Amounts and GST breakdown
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal taxableAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal cgstAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal sgstAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalOrderAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amountPaid;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal balanceDue;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalRefundedAmount;

    @Column(nullable = false)
    private Boolean partialPaymentAllowed;

    // Razorpay gateway identifiers
    @Column(length = 60)
    private String razorpayOrderId;

    @Column(length = 60)
    private String razorpayPaymentId;

    @Column(length = 256)
    private String razorpaySignature;

    @Column(nullable = false)
    private Boolean signatureVerified;

    @Column(length = 30)
    private String gatewayMode;

    @Column(length = 40)
    private String upiVpaOrCardLast4;

    // Retry and failure tracking
    @Column(nullable = false)
    private Integer retryCount;

    private LocalDateTime lastRetryAt;

    @Column(length = 60)
    private String failureCode;

    @Column(length = 300)
    private String failureReason;

    // Notification audit
    @Column(nullable = false)
    private Boolean emailInvoiceSent;

    private LocalDateTime emailInvoiceSentAt;

    @Column(nullable = false)
    private Boolean whatsappConfirmationSent;

    private LocalDateTime whatsappConfirmationSentAt;

    @Column(length = 80)
    private String whatsappMessageId;

    private LocalDateTime paidAt;

    // Payment installments
    @OneToMany(
        mappedBy = "paymentTransaction",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @OrderBy("installmentNumber ASC")
    @Builder.Default
    private List<PaymentInstallment> installments = new ArrayList<>();

    // Refund records
    @OneToMany(
        mappedBy = "paymentTransaction",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @OrderBy("createdAt DESC")
    @Builder.Default
    private List<PaymentRefundRecord> refunds = new ArrayList<>();

    // Individual Razorpay payment attempts
    @OneToMany(
        mappedBy = "paymentTransaction",
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    @OrderBy("attemptNumber ASC")
    @Builder.Default
    private List<PaymentAttempt> attempts = new ArrayList<>();

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // Helper method to add installments
    public void addInstallment(PaymentInstallment installment) {
        installment.setPaymentTransaction(this);
        this.installments.add(installment);
    }

    // Helper method to add refunds
    public void addRefund(PaymentRefundRecord refund) {
        refund.setPaymentTransaction(this);
        this.refunds.add(refund);
    }

    // Helper method to add payment attempts
    public void addAttempt(PaymentAttempt attempt) {
        attempt.setPaymentTransaction(this);
        this.attempts.add(attempt);
    }
}
