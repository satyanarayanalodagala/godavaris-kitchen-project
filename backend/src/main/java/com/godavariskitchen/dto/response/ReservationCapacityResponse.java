package com.godavariskitchen.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.TableType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationCapacityResponse {

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate checkDate;

    @JsonFormat(pattern = "hh:mm a")
    private LocalTime checkTime;
    private String displayTime;
    private String mealSession;

    private int totalTables;
    private int totalSeatCapacity;
    private int bookedTables;
    private int bookedGuests;
    private int availableTables;
    private int availableSeatCapacity;
    private double occupancyPercentage;
    private String capacityStatus; // AVAILABLE, LIMITED_AVAILABILITY, FULLY_BOOKED

    private List<TableTypeCapacitySummary> breakdownByType;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TableTypeCapacitySummary {
        private TableType tableType;
        private int totalTables;
        private int availableTables;
        private int maxCapacityPerTable;
        private boolean canAccommodate;
    }
}