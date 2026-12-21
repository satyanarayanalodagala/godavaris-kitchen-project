package com.godavariskitchen.dto.response;

import java.time.LocalTime;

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
public class TimeSlotResponse {

    private LocalTime slotTime;          // e.g. 19:30:00 (for internal/API bindings)
    private String displayTime;          // e.g. "07:30 PM" (12-hour Indian format)
    private String mealSession;          // "LUNCH" or "DINNER"
    private boolean available;           // true if matching tables are free
    private int remainingTables;        // Number of available matching tables
    private String statusReason;         // "AVAILABLE", "FULLY_BOOKED", or "PAST_TIME"
}