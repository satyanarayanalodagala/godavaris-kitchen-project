
package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.InvoiceHistoryRequest;
import com.godavariskitchen.dto.response.InvoiceHistoryResponse;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.InvoiceHistoryService;
import com.godavariskitchen.service.OrderService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/invoices")
@RequiredArgsConstructor
public class InvoiceHistoryController {

    private final InvoiceHistoryService invoiceHistoryService;

    private final OrderService orderService;

    // ==========================================
    // GET INVOICE HISTORY
    // ==========================================

    @GetMapping("/history")
    public ResponseEntity<List<InvoiceHistoryResponse>> getInvoiceHistory(
            Authentication authentication,
            @RequestParam(required = false) String status) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        InvoiceHistoryRequest request = null;

        if (status != null && !status.isBlank()) {

            request = new InvoiceHistoryRequest();
            request.setStatus(status);
        }

        List<InvoiceHistoryResponse> history =
                invoiceHistoryService.getInvoiceHistory(
                        customerId,
                        request
                );

        return ResponseEntity.ok(history);
    }

    // ==========================================
    // GET SINGLE INVOICE
    // ==========================================

    @GetMapping("/history/{invoiceId}")
    public ResponseEntity<InvoiceHistoryResponse> getInvoiceById(
            Authentication authentication,
            @PathVariable Long invoiceId) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        InvoiceHistoryResponse response =
                invoiceHistoryService.getInvoiceById(
                        customerId,
                        invoiceId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CREATE INVOICE FROM ORDER
    // ==========================================

    @PostMapping("/create/{orderId}")
    public ResponseEntity<InvoiceHistoryResponse> createInvoice(
            Authentication authentication,
            @PathVariable Long orderId) {

        // ==========================================
        // GET LOGGED-IN CUSTOMER
        // ==========================================

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        // ==========================================
        // GET CUSTOMER ORDER
        // ==========================================

        Order order =
                orderService.getOrderById(
                        customerId,
                        orderId
                );

        // ==========================================
        // CREATE INVOICE
        // ==========================================

        InvoiceHistoryResponse response =
                invoiceHistoryService.createInvoice(
                        order
                );

        return ResponseEntity.ok(response);
    }
}

