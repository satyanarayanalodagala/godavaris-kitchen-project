package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.common.ApiResponse;
import com.godavariskitchen.dto.request.ReservationRequest;
import com.godavariskitchen.dto.response.ReservationResponse;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.ReservationService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/customer/reservations")
@Validated
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(
            ReservationService reservationService) {

        this.reservationService = reservationService;
    }

    // ==========================================
    // CREATE RESERVATION
    // ==========================================

    @PostMapping
    public ResponseEntity<ApiResponse<ReservationResponse>>
    createReservation(
            @Valid @RequestBody ReservationRequest request,
            Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        ReservationResponse reservation =
                reservationService.createReservation(
                        customerId,
                        request);

        ApiResponse<ReservationResponse> response =
                ApiResponse.<ReservationResponse>builder()
                        .success(true)
                        .message("Reservation created successfully")
                        .data(reservation)
                        .build();

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==========================================
    // GET RESERVATION BY ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReservationResponse>>
    getReservation(
            @PathVariable
            @Positive(message = "Reservation ID must be positive")
            Long id,
            Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        ReservationResponse reservation =
                reservationService.getReservation(id);

        if (!reservation.getCustomerId()
                .equals(customerId)) {

            throw new RuntimeException(
                    "You are not allowed to view this reservation");
        }

        ApiResponse<ReservationResponse> response =
                ApiResponse.<ReservationResponse>builder()
                        .success(true)
                        .message("Reservation fetched successfully")
                        .data(reservation)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET CUSTOMER RESERVATIONS
    // ==========================================

    @GetMapping
    public ResponseEntity<ApiResponse<List<ReservationResponse>>>
    getCustomerReservations(
            Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        List<ReservationResponse> reservations =
                reservationService.getCustomerReservations(
                        customerId);

        ApiResponse<List<ReservationResponse>> response =
                ApiResponse.<List<ReservationResponse>>builder()
                        .success(true)
                        .message(
                                "Customer reservations fetched successfully")
                        .data(reservations)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // UPDATE RESERVATION
    // ==========================================

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ReservationResponse>>
    updateReservation(
            @PathVariable
            @Positive(message = "Reservation ID must be positive")
            Long id,
            @Valid @RequestBody ReservationRequest request,
            Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        ReservationResponse reservation =
                reservationService.updateReservation(
                        id,
                        customerId,
                        request);

        ApiResponse<ReservationResponse> response =
                ApiResponse.<ReservationResponse>builder()
                        .success(true)
                        .message("Reservation updated successfully")
                        .data(reservation)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CANCEL RESERVATION
    // ==========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>>
    cancelReservation(
            @PathVariable
            @Positive(message = "Reservation ID must be positive")
            Long id,
            Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        reservationService.cancelReservation(
                id,
                customerId);

        ApiResponse<Void> response =
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Reservation cancelled successfully")
                        .build();

        return ResponseEntity.ok(response);
    }
}