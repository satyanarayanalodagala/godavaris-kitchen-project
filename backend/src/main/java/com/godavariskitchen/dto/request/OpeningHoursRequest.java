package com.godavariskitchen.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class OpeningHoursRequest {

    private static final String TIME_12H_PATTERN =
            "^(1[0-2]|0?[1-9]):[0-5][0-9](:[0-5][0-9])?\\s?(?i)(AM|PM)$";

    @NotBlank(message = "Day of week is required")
    @Pattern(
        regexp = "(?i)Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday",
        message = "Day of week must be a valid weekday"
    )
    private String dayOfWeek;

    @JsonAlias("openTime")
    @NotBlank(message = "Opening time is required")
    @Pattern(
        regexp = TIME_12H_PATTERN,
        message = "Opening time must be in 12-hour format (e.g. 11:30 AM)"
    )
    private String openingTime;

    @JsonAlias("closeTime")
    @NotBlank(message = "Closing time is required")
    @Pattern(
        regexp = TIME_12H_PATTERN,
        message = "Closing time must be in 12-hour format (e.g. 11:00 PM)"
    )
    private String closingTime;

    private String note;

    private Boolean closed = false;

    private Boolean active = true;

    public OpeningHoursRequest() {
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public String getOpeningTime() {
        return openingTime;
    }

    public void setOpeningTime(String openingTime) {
        this.openingTime = openingTime;
    }

    public String getClosingTime() {
        return closingTime;
    }

    public void setClosingTime(String closingTime) {
        this.closingTime = closingTime;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Boolean getClosed() {
        return closed;
    }

    public void setClosed(Boolean closed) {
        this.closed = closed;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}