package com.godavariskitchen.dto.response;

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
public class DeliveryFeedbackResponse {

    private Long id;
    private Long deliveryId;
    private String trackingNumber;
    private Long customerId;
    private Long driverId;
    private String driverName;
    private Integer overallRating;
    private Integer foodQualityRating;
    private Integer deliveryPartnerRating;
    private Integer packagingRating;
    private String quickTags;
    private String comments;
    private Boolean recommendToFriends;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime submittedAt;
}