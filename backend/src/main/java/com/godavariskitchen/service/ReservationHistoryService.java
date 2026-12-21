package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.ReservationHistoryRequest;
import com.godavariskitchen.dto.response.ReservationHistoryResponse;

public interface ReservationHistoryService {

    List<ReservationHistoryResponse> getReservationHistory(
            Long customerId,
            ReservationHistoryRequest request
    );

    ReservationHistoryResponse getReservationById(
            Long customerId,
            Long reservationId
    );
}