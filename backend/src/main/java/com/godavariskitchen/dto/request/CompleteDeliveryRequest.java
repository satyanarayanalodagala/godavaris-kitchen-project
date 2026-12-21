package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class CompleteDeliveryRequest {

    private String otp;

    private Boolean codCollected;

    private BigDecimal collectedAmount;

    private Double latitude;

    private Double longitude;

    private String handoverNote;
}