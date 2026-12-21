package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.PaymentHistoryRequest;
import com.godavariskitchen.dto.response.PaymentHistoryResponse;

public interface PaymentHistoryService {

    List<PaymentHistoryResponse> getPaymentHistory(
            Long customerId,
            PaymentHistoryRequest request
    );

    PaymentHistoryResponse getPaymentById(
            Long customerId,
            Long paymentId
    );
}