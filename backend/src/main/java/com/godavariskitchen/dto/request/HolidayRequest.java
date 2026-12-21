package com.godavariskitchen.dto.request;

import java.time.LocalDate;

import com.godavariskitchen.enums.HolidayType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HolidayRequest {

    @NotNull(message = "Holiday date is required")
    private LocalDate holidayDate;

    @NotBlank(message = "Holiday title is required")
    private String title;

    private HolidayType holidayType;

    @Pattern(
        regexp = "^(?i)(0?[1-9]|1[0-2]):[0-5][0-9](:[0-5][0-9])?\\s?(AM|PM)$",
        message = "specialOpenTime must be in 12-hour format (e.g. 12:00 PM)"
    )
    private String specialOpenTime;

    @Pattern(
        regexp = "^(?i)(0?[1-9]|1[0-2]):[0-5][0-9](:[0-5][0-9])?\\s?(AM|PM)$",
        message = "specialCloseTime must be in 12-hour format (e.g. 10:00 PM)"
    )
    private String specialCloseTime;

    private String description;
    private Boolean active;
}