
package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.enums.ReviewStatus;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RestaurantReviewResponse {

    private Long id;

    private Long customerId;

    private String customerName;

    private Integer rating;

    private String comments;

    private ReviewStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
