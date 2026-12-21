package com.godavariskitchen.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.TableType;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WaitlistRequest {

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    private String customerName;
    private String customerPhone;

    private TableType tableType;

    @NotNull(message = "Requested date is required")
    @FutureOrPresent(message = "Requested date cannot be in the past")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate requestedDate;

    @NotNull(message = "Requested time is required")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "hh:mm a", locale = "en")
    private LocalTime requestedTime;

    private Integer numberOfGuests;
    private Integer adults;
    private Integer children;

    private String specialRequest;
}