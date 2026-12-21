package com.godavariskitchen.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.HolidayType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HolidayResponse {

    private Long id;
    private LocalDate holidayDate;
    private String title;
    private HolidayType holidayType;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "hh:mm a", locale = "en")
    private LocalTime specialOpenTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "hh:mm a", locale = "en")
    private LocalTime specialCloseTime;

    private String description;
    private Boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}