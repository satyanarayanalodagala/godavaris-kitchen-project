package com.godavariskitchen.dto.response;

import java.util.List;
import java.util.Map;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeliveryRatingsSummaryResponse {
    private Long partnerId;
    private String partnerCode;
    private String partnerName;
    private Double averageRating;
    private Integer totalRatingsCount;
    private Integer fiveStarCount;
    private Integer fourStarCount;
    private Integer threeOrBelowCount;
    private Map<Integer, Long> ratingDistribution;
    private List<DeliveryRatingItemResponse> recentReviews;

    @Data
    @Builder
    public static class DeliveryRatingItemResponse {
        private Long assignmentId;
        private String deliveryCode;
        private Long referenceOrderId;
        private String customerName;
        private Integer rating;
        private String feedback;
        private String deliveredAt;
    }
}