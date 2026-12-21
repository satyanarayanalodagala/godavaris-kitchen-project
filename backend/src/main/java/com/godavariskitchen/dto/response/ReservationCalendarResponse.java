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
public class ReservationCalendarResponse {

    private LocalDate startDate;
    private LocalDate endDate;
    private int totalDays;
    private long grandTotalReservations;
    private long grandTotalGuests;
    private List<ReservationCalendarDayDto> days;
}