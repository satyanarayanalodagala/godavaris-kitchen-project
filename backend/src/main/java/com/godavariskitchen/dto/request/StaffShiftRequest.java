package com.godavariskitchen.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;

import com.godavariskitchen.enums.AttendanceStatus;
import com.godavariskitchen.enums.ShiftType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StaffShiftRequest {

    @NotBlank(message = "Staff name is required")
    private String staffName;

    @NotBlank(message = "Staff role is required")
    private String staffRole;

    private LocalDate shiftDate;

    @NotNull(message = "Shift type is required")
    private ShiftType shiftType;

    private LocalTime checkInTime;
    private LocalTime checkOutTime;
    private AttendanceStatus status;
    private String notes;
}