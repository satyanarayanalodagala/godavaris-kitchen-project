package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryFeedbackRequest {

    @NotNull(message = "Overall rating is required")
    @Min(value = 1, message = "Overall rating must be between 1 and 5")
    @Max(value = 5, message = "Overall rating must be between 1 and 5")
    private Integer overallRating;

    @NotNull(message = "Food quality rating is required")
    @Min(value = 1, message = "Food quality rating must be between 1 and 5")
    @Max(value = 5, message = "Food quality rating must be between 1 and 5")
    private Integer foodQualityRating;

    @NotNull(message = "Delivery partner rating is required")
    @Min(value = 1, message = "Delivery partner rating must be between 1 and 5")
    @Max(value = 5, message = "Delivery partner rating must be between 1 and 5")
    private Integer deliveryPartnerRating;

    @Min(value = 1, message = "Packaging rating must be between 1 and 5")
    @Max(value = 5, message = "Packaging rating must be between 1 and 5")
    private Integer packagingRating;

    @Size(max = 250, message = "Quick tags must not exceed 250 characters")
    private String quickTags;

    @Size(max = 1000, message = "Comments must not exceed 1000 characters")
    private String comments;

    private Boolean recommendToFriends;
}