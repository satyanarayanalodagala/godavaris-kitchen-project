package com.godavariskitchen.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.godavariskitchen.dto.request.PaymentHistoryRequest;
import com.godavariskitchen.dto.response.PaymentHistoryResponse;
import com.godavariskitchen.entity.PaymentHistory;
import com.godavariskitchen.enums.PaymentHistoryStatus;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.PaymentHistoryRepository;
import com.godavariskitchen.service.PaymentHistoryService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentHistoryServiceImpl
        implements PaymentHistoryService {

    private final PaymentHistoryRepository paymentHistoryRepository;

    // ==========================================
    // GET PAYMENT HISTORY
    // ==========================================

    @Override
    public List<PaymentHistoryResponse> getPaymentHistory(
            Long customerId,
            PaymentHistoryRequest request) {

        List<PaymentHistory> payments =
                paymentHistoryRepository
                        .findByCustomerIdOrderByPaymentDateDesc(
                                customerId
                        );

        // ==========================================
        // OPTIONAL STATUS FILTERING
        // ==========================================

        if (request != null
                && request.getStatus() != null
                && !request.getStatus().isBlank()) {

            PaymentHistoryStatus status;

            try {

                status = PaymentHistoryStatus.valueOf(
                        request.getStatus()
                                .trim()
                                .toUpperCase()
                );

            } catch (IllegalArgumentException exception) {

                throw new IllegalArgumentException(
                        "Invalid payment status: "
                                + request.getStatus()
                );
            }

            payments = payments.stream()
                    .filter(payment ->
                            payment.getStatus() == status)
                    .collect(Collectors.toList());
        }

        // ==========================================
        // CONVERT ENTITY → RESPONSE
        // ==========================================

        return payments.stream()
                .map(PaymentHistoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    // ==========================================
    // GET SINGLE PAYMENT
    // ==========================================

    @Override
    public PaymentHistoryResponse getPaymentById(
            Long customerId,
            Long paymentId) {

        PaymentHistory paymentHistory =
                paymentHistoryRepository
                        .findByIdAndCustomerId(
                                paymentId,
                                customerId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Payment not found for this customer"
                                ));

        return PaymentHistoryResponse
                .fromEntity(paymentHistory);
    }
}