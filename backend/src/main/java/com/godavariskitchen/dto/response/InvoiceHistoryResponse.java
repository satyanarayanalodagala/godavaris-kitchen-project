
package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.godavariskitchen.entity.InvoiceHistory;
import com.godavariskitchen.enums.InvoiceStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceHistoryResponse {

    // ==========================================
    // BASIC INFORMATION
    // ==========================================

    private Long id;

    private Long customerId;

    private Long orderId;

    private String invoiceNumber;

    // ==========================================
    // AMOUNT INFORMATION
    // ==========================================

    private BigDecimal subtotal;

    private BigDecimal taxAmount;

    private BigDecimal discountAmount;

    private BigDecimal totalAmount;

    // ==========================================
    // STATUS
    // ==========================================

    private InvoiceStatus status;

    // ==========================================
    // DATE INFORMATION
    // ==========================================

    private LocalDateTime invoiceDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // ENTITY → RESPONSE
    // ==========================================

    public static InvoiceHistoryResponse fromEntity(
            InvoiceHistory invoiceHistory) {

        return InvoiceHistoryResponse.builder()
                .id(invoiceHistory.getId())
                .customerId(invoiceHistory.getCustomerId())
                .orderId(invoiceHistory.getOrderId())
                .invoiceNumber(
                        invoiceHistory.getInvoiceNumber())
                .subtotal(
                        invoiceHistory.getSubtotal())
                .taxAmount(
                        invoiceHistory.getTaxAmount())
                .discountAmount(
                        invoiceHistory.getDiscountAmount())
                .totalAmount(
                        invoiceHistory.getTotalAmount())
                .status(
                        invoiceHistory.getStatus())
                .invoiceDate(
                        invoiceHistory.getInvoiceDate())
                .createdAt(
                        invoiceHistory.getCreatedAt())
                .updatedAt(
                        invoiceHistory.getUpdatedAt())
                .build();
    }
}

