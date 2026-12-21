package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaxReservationsRequest {

    @NotNull
    @Min(1)
    private Integer maxReservationsPerSlot;

    @NotNull
    @Min(1)
    private Integer maxReservationsPerDay;

    @NotNull
    @Min(1)
    private Integer maxPartySize;

    @NotNull
    @Min(1)
    private Integer advanceBookingDays;
}