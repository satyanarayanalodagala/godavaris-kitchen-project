package com.godavariskitchen.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReservationRequest {

    @NotNull(message = "Reservation date is required")
    @Future(message = "Reservation date must be in the future")
    private LocalDateTime reservationDate;

    @NotNull(message = "Number of guests is required")
    @Min(
            value = 1,
            message = "Number of guests must be at least 1"
    )
    @Max(
            value = 100,
            message = "Number of guests must not exceed 100"
    )
    private Integer numberOfGuests;

    @Size(
            max = 500,
            message = "Special request must not exceed 500 characters"
    )
    private String specialRequest;
}