package com.godavariskitchen.dto.request;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduleDeliveryRequest {

    @NotNull(message = "Scheduled delivery date and time is required (dd-MM-yyyy hh:mm:ss a)")
    @Future(message = "Scheduled delivery time must be in the future")
    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime scheduledDeliveryTime;

    private String scheduleNote;
}