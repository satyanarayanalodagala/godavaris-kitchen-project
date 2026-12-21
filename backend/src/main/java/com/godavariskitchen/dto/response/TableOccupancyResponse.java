package com.godavariskitchen.dto.response;

import java.time.LocalDate;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TableOccupancyResponse {
    private LocalDate date;
    private int totalTables;
    private int occupiedTables;
    private int availableTables;
    private double tableOccupancyPercentage;
    private int totalSeatingCapacity;
    private int bookedGuests;
    private double seatOccupancyPercentage;
    private Map<String, Long> reservationStatusBreakdown;
}