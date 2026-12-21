package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.DineInOrderStatus;
import com.godavariskitchen.enums.PaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DineInInvoiceResponse {

    // ==========================================
    // INVOICE AND RESTAURANT DETAILS
    // ==========================================

    private String invoiceNumber;
    private String restaurantName;
    private String gstin;
    private String sacCode;

    // ==========================================
    // CUSTOMER AND RESERVATION DETAILS
    // ==========================================

    private Long orderId;
    private String orderNumber;
    private Long customerId;
    private Long reservationId;
    private String tableNumber;

    // ==========================================
    // ORDER AND PAYMENT STATUS
    // ==========================================

    private DineInOrderStatus orderStatus;
    private PaymentStatus paymentStatus;
    private String paymentMethod;

    // ==========================================
    // ORDER ITEMS
    // ==========================================

    private List<DineInOrderItemResponse> lineItems;

    // ==========================================
    // BILLING AND GST BREAKDOWN
    // ==========================================

    private BigDecimal subtotalAmount;

    private String cgstRate;
    private BigDecimal cgstAmount;

    private String sgstRate;
    private BigDecimal sgstAmount;

    private BigDecimal grandTotalAmount;

    // ==========================================
    // ADVANCE PAYMENT AND REMAINING BALANCE
    // ==========================================

    private BigDecimal advancePaidAmount;
    private BigDecimal remainingBalanceAmount;

    // ==========================================
    // INVOICE GENERATION — 12-HOUR FORMAT
    // ==========================================

    @JsonFormat(
            pattern = "yyyy-MM-dd hh:mm:ss a",
            locale = "en"
    )
    private LocalDateTime invoiceGeneratedAt;
}