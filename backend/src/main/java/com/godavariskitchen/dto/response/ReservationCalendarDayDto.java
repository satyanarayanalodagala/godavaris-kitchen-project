package com.godavariskitchen.dto.response;

import java.time.LocalDate;
import java.util.List;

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
public class ReservationCalendarDayDto {

    private LocalDate date;
    private long totalReservations;
    private long confirmedCount;
    private long pendingCount;
    private long cancelledCount;
    private int totalGuests;
    private String availabilityStatus; // "OPEN", "NEAR_CAPACITY", "FULLY_BOOKED"
    private List<ReserveTableResponse> reservations;
}