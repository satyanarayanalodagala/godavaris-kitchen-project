package com.godavariskitchen.dto.response;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.entity.OpeningHoursSlot;

public class OpeningHoursResponse {

    private Long id;
    private DayOfWeek dayOfWeek;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "hh:mm a", locale = "en")
    private LocalTime openTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "hh:mm a", locale = "en")
    private LocalTime closeTime;

    private Boolean closed;
    private Boolean active;
    private String note;
    private Instant updatedAt;

    public OpeningHoursResponse() {
    }

    public static OpeningHoursResponse fromEntity(OpeningHoursSlot slot) {
        if (slot == null) {
            return null;
        }

        OpeningHoursResponse response = new OpeningHoursResponse();
        response.setId(slot.getId());
        response.setDayOfWeek(slot.getDayOfWeek());
        response.setOpenTime(slot.getOpenTime());
        response.setCloseTime(slot.getCloseTime());
        response.setClosed(slot.getClosed());
        response.setActive(slot.getActive());
        response.setNote(slot.getNote());
        response.setUpdatedAt(slot.getUpdatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public LocalTime getOpenTime() {
        return openTime;
    }

    public void setOpenTime(LocalTime openTime) {
        this.openTime = openTime;
    }

    public LocalTime getCloseTime() {
        return closeTime;
    }

    public void setCloseTime(LocalTime closeTime) {
        this.closeTime = closeTime;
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

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}