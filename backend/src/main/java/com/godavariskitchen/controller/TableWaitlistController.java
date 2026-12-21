package com.godavariskitchen.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.WaitlistRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.ReserveTableResponse;
import com.godavariskitchen.dto.response.WaitlistResponse;
import com.godavariskitchen.service.TableWaitlistService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/waitlist")
public class TableWaitlistController {

    private final TableWaitlistService waitlistService;

    public TableWaitlistController(TableWaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    // ==========================================
    // 1. JOIN WAITLIST
    // ==========================================
    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<WaitlistResponse>> joinWaitlist(
            @Valid @RequestBody WaitlistRequest request) {

        WaitlistResponse response = waitlistService.joinWaitlist(request);
        return new ResponseEntity<>(
                ApiResponse.<WaitlistResponse>builder()
                        .success(true)
                        .message("Successfully added to dining waitlist")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    // ==========================================
    // 2. GET ACTIVE WAITLIST BY DATE
    // ==========================================
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<WaitlistResponse>>> getWaitlistByDate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<WaitlistResponse> list = waitlistService.getWaitlistByDate(date);
        return ResponseEntity.ok(
                ApiResponse.<List<WaitlistResponse>>builder()
                        .success(true)
                        .message("Active waitlist retrieved successfully")
                        .data(list)
                        .build()
        );
    }

    // ==========================================
    // 3. GET WAITLIST BY ID
    // ==========================================
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<WaitlistResponse>> getWaitlistById(@PathVariable Long id) {

        WaitlistResponse response = waitlistService.getWaitlistById(id);
        return ResponseEntity.ok(
                ApiResponse.<WaitlistResponse>builder()
                        .success(true)
                        .message("Waitlist details retrieved successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // 4. GET CUSTOMER WAITLIST
    // ==========================================
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<WaitlistResponse>>> getCustomerWaitlist(@PathVariable Long customerId) {

        List<WaitlistResponse> list = waitlistService.getCustomerWaitlist(customerId);
        return ResponseEntity.ok(
                ApiResponse.<List<WaitlistResponse>>builder()
                        .success(true)
                        .message("Customer waitlist entries retrieved successfully")
                        .data(list)
                        .build()
        );
    }

    // ==========================================
    // 5. CANCEL WAITLIST
    // ==========================================
    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<WaitlistResponse>> cancelWaitlist(@PathVariable Long id) {

        WaitlistResponse response = waitlistService.cancelWaitlist(id);
        return ResponseEntity.ok(
                ApiResponse.<WaitlistResponse>builder()
                        .success(true)
                        .message("Waitlist entry cancelled successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // 6. PROMOTE WAITLIST TO RESERVATION
    // ==========================================
    @PostMapping("/{id}/promote")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>> promoteWaitlistToReservation(@PathVariable Long id) {

        ReserveTableResponse response = waitlistService.promoteWaitlistToReservation(id);
        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>builder()
                        .success(true)
                        .message("Waitlist entry successfully promoted to confirmed reservation")
                        .data(response)
                        .build()
        );
    }
}