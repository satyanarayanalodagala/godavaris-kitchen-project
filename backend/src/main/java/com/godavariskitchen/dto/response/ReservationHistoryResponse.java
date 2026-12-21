package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.enums.ReservationStatus;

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
public class ReservationHistoryResponse {

    private Long id;

    private Long customerId;

    private LocalDateTime reservationDate;

    private Integer numberOfGuests;

    private ReservationStatus status;

    private String specialRequest;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public static ReservationHistoryResponse fromEntity(
            Reservation reservation) {

        return ReservationHistoryResponse.builder()
                .id(reservation.getId())
                .customerId(reservation.getCustomerId())
                .reservationDate(
                        reservation.getReservationDate())
                .numberOfGuests(
                        reservation.getNumberOfGuests())
                .status(
                        reservation.getStatus())
                .specialRequest(
                        reservation.getSpecialRequest())
                .createdAt(
                        reservation.getCreatedAt())
                .updatedAt(
                        reservation.getUpdatedAt())
                .build();
    }
}