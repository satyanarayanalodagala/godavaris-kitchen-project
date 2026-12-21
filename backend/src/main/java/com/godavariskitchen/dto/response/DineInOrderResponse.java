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
public class DineInOrderResponse {

    // ==========================================
    // ORDER DETAILS
    // ==========================================

    private Long id;

    private String orderNumber;

    private Long customerId;

    private Long reservationId;

    private Long tableId;

    private String tableNumber;

    private Boolean preOrder;

    private DineInOrderStatus status;

    private PaymentStatus paymentStatus;

    // ==========================================
    // RESERVATION AND KITCHEN INTEGRATION
    // ==========================================

    // Actual reservation date and time.
    // Angular converts this to 12-hour AM/PM format.

    @JsonFormat(
        pattern = "yyyy-MM-dd HH:mm:ss",
        locale = "en"
    )
    private LocalDateTime scheduledAt;

    // CONFIRMED, CHECKED_IN, COMPLETED, CANCELLED

    private String reservationStatus;

    // ==========================================
    // BILLING AND GST
    // ==========================================

    private BigDecimal subtotalAmount;

    private BigDecimal cgstAmount;

    private BigDecimal sgstAmount;

    private BigDecimal grandTotalAmount;

    // ==========================================
    // ADVANCE PAYMENT AND REMAINING BALANCE
    // ==========================================

    private BigDecimal requiredAdvanceAmount;

    private BigDecimal advancePaidAmount;

    private BigDecimal remainingBalanceAmount;

    private String paymentMethod;

    // ==========================================
    // FOOD PREPARATION
    // ==========================================

    private String specialInstructions;

    private Integer estimatedPrepMinutes;

    private String statusMessage;

    // ==========================================
    // CUSTOMER FEEDBACK
    // ==========================================

    private Integer foodRating;

    private Integer serviceRating;

    private String feedbackComment;

    // ==========================================
    // ORDER TIMINGS — 12-HOUR FORMAT
    // ==========================================

    @JsonFormat(
        pattern = "yyyy-MM-dd hh:mm:ss a",
        locale = "en"
    )
    private LocalDateTime readyAt;

    @JsonFormat(
        pattern = "yyyy-MM-dd hh:mm:ss a",
        locale = "en"
    )
    private LocalDateTime servedAt;

    // ==========================================
    // ORDER ITEMS
    // ==========================================

    private List<DineInOrderItemResponse> items;

    // ==========================================
    // AUDIT TIMINGS — 12-HOUR FORMAT
    // ==========================================

    @JsonFormat(
        pattern = "yyyy-MM-dd hh:mm:ss a",
        locale = "en"
    )
    private LocalDateTime createdAt;

    @JsonFormat(
        pattern = "yyyy-MM-dd hh:mm:ss a",
        locale = "en"
    )
    private LocalDateTime updatedAt;

}