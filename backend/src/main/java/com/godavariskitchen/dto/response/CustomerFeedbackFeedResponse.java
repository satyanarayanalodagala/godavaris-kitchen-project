package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerFeedbackFeedResponse {
    private String filterMaxRating;
    private int returnedCount;
    private List<FeedbackEntry> feedbackFeed;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FeedbackEntry {
        private Long reviewId;
        private Long menuId;
        private String menuItemName;
        private Long customerId;
        private String customerName;
        private Integer rating;
        private String reviewText;
        private String sentiment;
        private LocalDateTime submittedAt;
    }
}