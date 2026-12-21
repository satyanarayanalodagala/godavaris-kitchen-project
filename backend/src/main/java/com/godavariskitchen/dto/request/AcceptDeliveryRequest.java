package com.godavariskitchen.dto.request;

import lombok.Data;

@Data
public class AcceptDeliveryRequest {

    private Boolean accept = true;

    private String rejectionReason;

    private Double currentLatitude;

    private Double currentLongitude;

    private Integer revisedEtaMinutes;
}