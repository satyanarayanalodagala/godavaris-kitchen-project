package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.godavariskitchen.entity.PaymentHistory;
import com.godavariskitchen.enums.PaymentHistoryStatus;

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
public class PaymentHistoryResponse {

    private Long id;

    private Long customerId;

    private Long orderId;

    private String transactionId;

    private BigDecimal amount;

    private PaymentHistoryStatus status;

    private String paymentMethod;

    private LocalDateTime paymentDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public static PaymentHistoryResponse fromEntity(
            PaymentHistory paymentHistory) {

        return PaymentHistoryResponse.builder()
                .id(paymentHistory.getId())
                .customerId(paymentHistory.getCustomerId())
                .orderId(paymentHistory.getOrderId())
                .transactionId(
                        paymentHistory.getTransactionId())
                .amount(paymentHistory.getAmount())
                .status(paymentHistory.getStatus())
                .paymentMethod(
                        paymentHistory.getPaymentMethod())
                .paymentDate(
                        paymentHistory.getPaymentDate())
                .createdAt(
                        paymentHistory.getCreatedAt())
                .updatedAt(
                        paymentHistory.getUpdatedAt())
                .build();
    }
}