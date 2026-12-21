package com.godavariskitchen.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.godavariskitchen.dto.request.ReservationHistoryRequest;
import com.godavariskitchen.dto.response.ReservationHistoryResponse;
import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.service.ReservationHistoryService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReservationHistoryServiceImpl
        implements ReservationHistoryService {

    private final ReservationRepository reservationRepository;

    @Override
    public List<ReservationHistoryResponse> getReservationHistory(
            Long customerId,
            ReservationHistoryRequest request) {

        List<Reservation> reservations =
                reservationRepository
                        .findByCustomerIdOrderByReservationDateDesc(
                                customerId
                        );

        // Optional status filtering
        if (request != null
                && request.getStatus() != null
                && !request.getStatus().isBlank()) {

            ReservationStatus status;

            try {
                status = ReservationStatus.valueOf(
                        request.getStatus().trim().toUpperCase()
                );
            } catch (IllegalArgumentException exception) {

                throw new IllegalArgumentException(
                        "Invalid reservation status: "
                                + request.getStatus()
                );
            }

            reservations = reservations.stream()
                    .filter(reservation ->
                            reservation.getStatus() == status)
                    .collect(Collectors.toList());
        }

        return reservations.stream()
                .map(ReservationHistoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public ReservationHistoryResponse getReservationById(
            Long customerId,
            Long reservationId) {

        Reservation reservation =
                reservationRepository
                        .findByIdAndCustomerId(
                                reservationId,
                                customerId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Reservation not found for this customer"
                                ));

        return ReservationHistoryResponse
                .fromEntity(reservation);
    }
}