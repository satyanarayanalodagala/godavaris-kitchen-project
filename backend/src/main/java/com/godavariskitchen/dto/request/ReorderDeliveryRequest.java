package com.godavariskitchen.dto.request;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReorderDeliveryRequest {

    // Optional overrides — defaults to previous delivery's address & instructions
    private Long overrideAddressId;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime scheduledDeliveryTime;

    private String deliveryInstructions;

    private Boolean contactlessDelivery;
}