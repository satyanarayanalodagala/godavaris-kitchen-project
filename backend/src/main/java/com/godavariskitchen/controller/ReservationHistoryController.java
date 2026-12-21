package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.ReservationHistoryRequest;
import com.godavariskitchen.dto.response.ReservationHistoryResponse;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.ReservationHistoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/reservations")
@RequiredArgsConstructor
public class ReservationHistoryController {

    private final ReservationHistoryService reservationHistoryService;

    // ==========================================
    // GET RESERVATION HISTORY
    // ==========================================

    @GetMapping("/history")
    public ResponseEntity<List<ReservationHistoryResponse>>
            getReservationHistory(
                    Authentication authentication,
                    @RequestBody(required = false)
                    ReservationHistoryRequest request) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        List<ReservationHistoryResponse> history =
                reservationHistoryService.getReservationHistory(
                        customerId,
                        request
                );

        return ResponseEntity.ok(history);
    }

    // ==========================================
    // GET SINGLE RESERVATION FROM HISTORY
    // ==========================================

    @GetMapping("/history/{reservationId}")
    public ResponseEntity<ReservationHistoryResponse>
            getReservationById(
                    Authentication authentication,
                    @PathVariable Long reservationId) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        ReservationHistoryResponse response =
                reservationHistoryService.getReservationById(
                        customerId,
                        reservationId
                );

        return ResponseEntity.ok(response);
    }
}