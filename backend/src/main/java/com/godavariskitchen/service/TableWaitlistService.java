package com.godavariskitchen.service;

import java.time.LocalDate;
import java.util.List;

import com.godavariskitchen.dto.request.WaitlistRequest;
import com.godavariskitchen.dto.response.ReserveTableResponse;
import com.godavariskitchen.dto.response.WaitlistResponse;

public interface TableWaitlistService {

    WaitlistResponse joinWaitlist(WaitlistRequest request);

    WaitlistResponse getWaitlistById(Long id);

    List<WaitlistResponse> getWaitlistByDate(LocalDate date);

    List<WaitlistResponse> getCustomerWaitlist(Long customerId);

    WaitlistResponse cancelWaitlist(Long id);

    ReserveTableResponse promoteWaitlistToReservation(Long waitlistId);
}