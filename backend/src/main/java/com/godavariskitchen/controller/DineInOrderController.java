package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.DineInOrderCreateRequest;
import com.godavariskitchen.dto.request.DineInReorderRequest;
import com.godavariskitchen.dto.request.DiningFeedbackRequest;
import com.godavariskitchen.dto.request.PreOrderFoodRequest;
import com.godavariskitchen.dto.request.RemainingPaymentRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.DineInInvoiceResponse;
import com.godavariskitchen.dto.response.DineInOrderResponse;
import com.godavariskitchen.dto.response.TableBillResponse;
import com.godavariskitchen.service.DineInOrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/dine-in-orders")
@RequiredArgsConstructor
public class DineInOrderController {

    private final DineInOrderService dineInOrderService;

    // ==========================================
    // FEATURE #104: PRE-ORDER FOOD
    // ==========================================
    @PostMapping("/pre-order")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInOrderResponse>> createPreOrder(
            @Valid @RequestBody PreOrderFoodRequest request) {

        DineInOrderResponse response =
                dineInOrderService.createPreOrder(request);

        return new ResponseEntity<>(
                ApiResponse.<DineInOrderResponse>builder()
                        .success(true)
                        .message("Pre-order food placed successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    // ==========================================
    // FEATURE #105: ORDER CREATION (LIVE DINE-IN)
    // ==========================================
    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInOrderResponse>> createDineInOrder(
            @Valid @RequestBody DineInOrderCreateRequest request) {

        DineInOrderResponse response =
                dineInOrderService.createDineInOrder(request);

        return new ResponseEntity<>(
                ApiResponse.<DineInOrderResponse>builder()
                        .success(true)
                        .message("Dine-in order created successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    // ==========================================
    // FEATURE #106: ORDER STATUS
    // ==========================================
    @GetMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInOrderResponse>> getOrderStatus(
            @PathVariable Long id) {

        DineInOrderResponse response =
                dineInOrderService.getOrderStatus(id);

        return ResponseEntity.ok(
                ApiResponse.<DineInOrderResponse>builder()
                        .success(true)
                        .message("Dine-in order status retrieved successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #107: KITCHEN QUEUE
    // ==========================================
    @GetMapping("/kitchen-queue")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<DineInOrderResponse>>> getKitchenQueue() {

        List<DineInOrderResponse> queue =
                dineInOrderService.getKitchenQueue();

        return ResponseEntity.ok(
                ApiResponse.<List<DineInOrderResponse>>builder()
                        .success(true)
                        .message("Kitchen queue retrieved successfully")
                        .data(queue)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #108: READY STATUS
    // ==========================================
    @PutMapping("/{id}/ready")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInOrderResponse>> markOrderReady(
            @PathVariable Long id) {

        DineInOrderResponse response =
                dineInOrderService.markOrderReady(id);

        return ResponseEntity.ok(
                ApiResponse.<DineInOrderResponse>builder()
                        .success(true)
                        .message("Dine-in order marked as READY")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #109: SERVED STATUS
    // ==========================================
    @PutMapping("/{id}/serve")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInOrderResponse>> markOrderServed(
            @PathVariable Long id) {

        DineInOrderResponse response =
                dineInOrderService.markOrderServed(id);

        return ResponseEntity.ok(
                ApiResponse.<DineInOrderResponse>builder()
                        .success(true)
                        .message("Dine-in order marked as SERVED")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #110: REMAINING PAYMENT
    // Staff-recorded offline payment only.
    // Customer online payments use Razorpay.
    // ==========================================
    @PostMapping("/{id}/pay-remaining")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInOrderResponse>> payRemainingBalance(
            @PathVariable Long id,
            @Valid @RequestBody RemainingPaymentRequest request) {

        DineInOrderResponse response =
                dineInOrderService.payRemainingBalance(id, request);

        return ResponseEntity.ok(
                ApiResponse.<DineInOrderResponse>builder()
                        .success(true)
                        .message("Remaining payment recorded successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #111: INVOICE
    // ==========================================
    @GetMapping("/{id}/invoice")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInInvoiceResponse>> generateInvoice(
            @PathVariable Long id) {

        DineInInvoiceResponse invoice =
                dineInOrderService.generateInvoice(id);

        return ResponseEntity.ok(
                ApiResponse.<DineInInvoiceResponse>builder()
                        .success(true)
                        .message("GST tax invoice generated successfully")
                        .data(invoice)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #112: DINING FEEDBACK
    // ==========================================
    @PostMapping("/{id}/feedback")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInOrderResponse>> submitDiningFeedback(
            @PathVariable Long id,
            @Valid @RequestBody DiningFeedbackRequest request) {

        DineInOrderResponse response =
                dineInOrderService.submitDiningFeedback(id, request);

        return ResponseEntity.ok(
                ApiResponse.<DineInOrderResponse>builder()
                        .success(true)
                        .message("Dining feedback submitted successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #113: DINING HISTORY
    // ==========================================
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<DineInOrderResponse>>> getCustomerDiningHistory(
            @PathVariable Long customerId) {

        List<DineInOrderResponse> history =
                dineInOrderService.getCustomerDiningHistory(customerId);

        return ResponseEntity.ok(
                ApiResponse.<List<DineInOrderResponse>>builder()
                        .success(true)
                        .message("Customer dining history retrieved successfully")
                        .data(history)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #114: REORDER
    // ==========================================
    @PostMapping("/{id}/reorder")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DineInOrderResponse>> reorderDineInOrder(
            @PathVariable Long id,
            @Valid @RequestBody DineInReorderRequest request) {

        DineInOrderResponse response =
                dineInOrderService.reorderDineInOrder(id, request);

        return new ResponseEntity<>(
                ApiResponse.<DineInOrderResponse>builder()
                        .success(true)
                        .message("Dine-in reorder placed successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    // ==========================================
    // FEATURE #115: TABLE BILLING
    // ==========================================
    @GetMapping("/table/{tableId}/bill")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<TableBillResponse>> getTableBill(
            @PathVariable Long tableId) {

        TableBillResponse bill =
                dineInOrderService.getTableBill(tableId);

        return ResponseEntity.ok(
                ApiResponse.<TableBillResponse>builder()
                        .success(true)
                        .message("Consolidated table bill generated successfully")
                        .data(bill)
                        .build()
        );
    }
}