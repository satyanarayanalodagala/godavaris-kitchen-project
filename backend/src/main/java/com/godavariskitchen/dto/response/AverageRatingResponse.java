package com.godavariskitchen.dto.response;

import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AverageRatingResponse {
    private double overallAverageRating;
    private long totalReviewsCount;
    private Map<Integer, Long> starDistribution;
    private List<MenuItemRatingSummary> menuItemRatings;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MenuItemRatingSummary {
        private Long menuId;
        private String itemName;
        private double averageRating;
        private long reviewCount;
    }
}