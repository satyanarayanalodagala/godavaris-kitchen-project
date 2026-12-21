package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.ReservationRequest;
import com.godavariskitchen.dto.response.ReservationResponse;

public interface ReservationService {

    ReservationResponse createReservation(
            Long customerId,
            ReservationRequest request
    );

    ReservationResponse getReservation(
            Long id
    );

    List<ReservationResponse> getCustomerReservations(
            Long customerId
    );

    ReservationResponse updateReservation(
            Long id,
            Long customerId,
            ReservationRequest request
    );

    void cancelReservation(
            Long id,
            Long customerId
    );
}