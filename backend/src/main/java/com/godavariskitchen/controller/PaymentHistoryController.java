
package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.PaymentHistoryRequest;
import com.godavariskitchen.dto.response.PaymentHistoryResponse;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.PaymentHistoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/payments")
@RequiredArgsConstructor
public class PaymentHistoryController {

    private final PaymentHistoryService paymentHistoryService;

    /**
     * Get payment history for the authenticated customer.
     * Optional status filtering is supported through a query parameter.
     */
    @GetMapping("/history")
    public ResponseEntity<List<PaymentHistoryResponse>> getPaymentHistory(
            Authentication authentication,
            @RequestParam(required = false) String status) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId = userDetails.getUser().getId();

        PaymentHistoryRequest request = new PaymentHistoryRequest();
        request.setStatus(status);

        List<PaymentHistoryResponse> history =
                paymentHistoryService.getPaymentHistory(
                        customerId,
                        request
                );

        return ResponseEntity.ok(history);
    }

    /**
     * Get an individual payment-history record
     * belonging to the authenticated customer.
     */
    @GetMapping("/history/{paymentId}")
    public ResponseEntity<PaymentHistoryResponse> getPaymentById(
            Authentication authentication,
            @PathVariable Long paymentId) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId = userDetails.getUser().getId();

        PaymentHistoryResponse response =
                paymentHistoryService.getPaymentById(
                        customerId,
                        paymentId
                );

        return ResponseEntity.ok(response);
    }
}
