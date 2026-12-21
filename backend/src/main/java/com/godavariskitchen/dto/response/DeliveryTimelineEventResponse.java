package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.DeliveryStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryTimelineEventResponse {

    private Long id;
    private DeliveryStatus status;
    private String eventTitle;
    private String description;
    private String actor;
    private Double latitude;
    private Double longitude;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime eventTime;
}