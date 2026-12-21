package com.godavariskitchen.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.TableType;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class ReserveTableRequest {

    // ==========================================
    // CUSTOMER
    // ==========================================

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    // ==========================================
    // OPTIONAL SPECIFIC TABLE
    // ==========================================

    private Long tableId;

    // ==========================================
    // TABLE TYPE PREFERENCE
    // ==========================================

    private TableType tableType;

    // ==========================================
    // RESERVATION DATE
    // ==========================================

    @NotNull(message = "Reservation date is required")
    @FutureOrPresent(message = "Reservation date cannot be in the past")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reservationDate;

    // ==========================================
    // RESERVATION TIME (12-Hour Indian Format: "hh:mm a")
    // ==========================================

    @NotNull(message = "Reservation time is required")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "hh:mm a", locale = "en")
    private LocalTime reservationTime;

    // ==========================================
    // GUEST COUNT BREAKDOWN (FEATURE #90)
    // ==========================================

    @Min(value = 1, message = "At least 1 adult guest is required")
    @Max(value = 20, message = "Online self-booking cannot exceed 20 guests")
    private Integer adults;

    @Min(value = 0, message = "Children count cannot be negative")
    private Integer children;

    // ==========================================
    // TOTAL NUMBER OF GUESTS (Fallback / Combined)
    // ==========================================

    @Min(value = 1, message = "At least one guest is required")
    @Max(value = 20, message = "Online self-booking cannot exceed 20 guests")
    private Integer numberOfGuests;

    // ==========================================
    // SPECIAL REQUEST
    // ==========================================

    @Size(max = 500, message = "Special request cannot exceed 500 characters")
    private String specialRequest;

    // Explicit getter and setter to ensure compiler resolution
    public TableType getTableType() {
        return tableType;
    }

    public void setTableType(TableType tableType) {
        this.tableType = tableType;
    }
}